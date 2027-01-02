package redisstreams

import (
	"context"
	"errors"
	"fmt"
	"log/slog"
	"time"

	"github.com/redis/go-redis/v9"
)

type Handler = EventHandler

type Consumer struct {
	client   *Client
	stream   string
	group    string
	consumer string
	logger   *slog.Logger
}

func NewConsumer(
	client *Client,
	stream string,
	group string,
	consumer string,
	logger *slog.Logger,
) *Consumer {
	return &Consumer{
		client:   client,
		stream:   stream,
		group:    group,
		consumer: consumer,
		logger:   logger,
	}
}

func (c *Consumer) Run(
	ctx context.Context,
	handler Handler,
) error {
	for {
		if ctx.Err() != nil {
			return nil
		}

		c.recoverPending(ctx, handler)

		messages, err := c.client.Read(
			ctx,
			c.stream,
			c.group,
			c.consumer,
			10,
			5*time.Second,
		)
		if err != nil {
			if ctx.Err() != nil {
				return nil
			}

			c.logger.Error("failed to read messages", "error", err)
			continue
		}

		c.processMessages(ctx, messages, handler)
	}
}

func (c *Consumer) recoverPending(
	ctx context.Context,
	handler Handler,
) {
	messages, _, err := c.client.ClaimPending(
		ctx,
		c.stream,
		c.group,
		c.consumer,
		"0-0",
		time.Minute,
		10,
	)
	if err != nil {
		if ctx.Err() == nil {
			c.logger.Error("failed to recover pending messages", "error", err)
		}
		return
	}

	if len(messages) == 0 {
		return
	}

	c.logger.Info(
		"recovered pending messages",
		"count", len(messages),
	)

	c.processMessages(ctx, messages, handler)
}

func (c *Consumer) processMessages(
	ctx context.Context,
	messages []redis.XMessage,
	handler Handler,
) {
	for _, message := range messages {
		if ctx.Err() != nil {
			return
		}

		if err := c.processMessage(ctx, message, handler); err != nil {
			c.logger.Error(
				"failed to process message",
				"stream", c.stream,
				"group", c.group,
				"consumer", c.consumer,
				"message_id", message.ID,
				"error", err,
			)
		}
	}
}

func (c *Consumer) processMessage(
	ctx context.Context,
	message redis.XMessage,
	handler EventHandler,
) error {
	event, err := DecodeEvent(message)
	if err != nil {
		return c.dropMessage(ctx, message, "invalid event", err)
	}

	if event.IsExpired(time.Now()) {
		return c.dropMessage(ctx, message, "expired event", nil)
	}

	if err := handler(ctx, event); err != nil {
		if errors.Is(err, ErrInvalidEvent) {
			return c.dropMessage(ctx, message, "unsupported event type", err)
		}

		// Временная ошибка. Оставляем сообщение в PEL.
		return fmt.Errorf("handle event %s: %w", event.EventID, err)
	}

	return c.client.Complete(ctx, c.stream, c.group, message.ID)
}

func (c *Consumer) dropMessage(
	ctx context.Context,
	message redis.XMessage,
	reason string,
	cause error,
) error {
	if err := c.client.Complete(ctx, c.stream, c.group, message.ID); err != nil {
		return fmt.Errorf("drop message %s: %w", message.ID, err)
	}

	if cause != nil {
		c.logger.Warn(
			"message dropped",
			"message_id", message.ID,
			"reason", reason,
			"error", cause,
		)
	} else {
		c.logger.Warn(
			"message dropped",
			"message_id", message.ID,
			"reason", reason,
		)
	}

	return nil
}
