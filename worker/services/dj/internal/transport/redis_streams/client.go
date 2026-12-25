package redisstreams

import (
	"context"
	"fmt"
	"strings"
	"time"

	"github.com/redis/go-redis/v9"
)

type Client struct {
	client *redis.Client
}

func NewClient(client *redis.Client) *Client {
	return &Client{client: client}
}

func (c *Client) EnsureConsumerGroup(
	ctx context.Context,
	stream string,
	group string,
) error {
	err := c.client.XGroupCreateMkStream(
		ctx,
		stream,
		group,
		"0",
	).Err()

	if err != nil {
		if strings.Contains(err.Error(), "BUSYGROUP") {
			return nil
		}

		return fmt.Errorf("create consumer group %s: %w", group, err)
	}

	return nil
}

func (c *Client) Read(
	ctx context.Context,
	stream string,
	group string,
	consumer string,
	count int64,
	block time.Duration,
) ([]redis.XMessage, error) {
	result, err := c.client.XReadGroup(ctx, &redis.XReadGroupArgs{
		Group:    group,
		Consumer: consumer,
		Streams:  []string{stream, ">"},
		Count:    count,
		Block:    block,
	}).Result()

	if err != nil {
		if err == redis.Nil {
			return nil, nil
		}

		return nil, fmt.Errorf("read stream %s: %w", stream, err)
	}

	var messages []redis.XMessage

	for _, streamResult := range result {
		messages = append(messages, streamResult.Messages...)
	}

	return messages, nil
}

func (c *Client) Ack(
	ctx context.Context,
	stream string,
	group string,
	messageID string,
) error {
	if err := c.client.XAck(ctx, stream, group, messageID).Err(); err != nil {
		return fmt.Errorf("ack message %s: %w", messageID, err)
	}

	return nil
}

func (c *Client) Publish(
	ctx context.Context,
	stream string,
	event StreamEvent,
) (string, error) {
	values := map[string]interface{}{
		"eventId":   event.EventID,
		"type":      event.Type,
		"payload":   event.Payload,
		"createdAt": event.CreatedAt,
		"expiresAt": event.ExpiresAt,
	}

	id, err := c.client.XAdd(ctx, &redis.XAddArgs{
		Stream: stream,
		Values: values,
	}).Result()

	if err != nil {
		return "", fmt.Errorf("publish event to %s: %w", stream, err)
	}

	return id, nil
}

func (c *Client) ClaimPending(
	ctx context.Context,
	stream string,
	group string,
	consumer string,
	start string,
	minIdle time.Duration,
	count int64,
) ([]redis.XMessage, string, error) {
	messages, next, err := c.client.XAutoClaim(
		ctx,
		&redis.XAutoClaimArgs{
			Stream:   stream,
			Group:    group,
			Consumer: consumer,
			MinIdle:  minIdle,
			Start:    start,
			Count:    count,
		},
	).Result()

	if err != nil {
		return nil, "", fmt.Errorf("claim pending messages: %w", err)
	}

	return messages, next, nil
}

func (c *Client) Complete(
	ctx context.Context,
	stream string,
	group string,
	messageID string,
) error {
	pipe := c.client.TxPipeline()

	pipe.XAck(ctx, stream, group, messageID)
	pipe.XDel(ctx, stream, messageID)

	if _, err := pipe.Exec(ctx); err != nil {
		return fmt.Errorf(
			"ack and delete message %s: %w",
			messageID,
			err,
		)
	}

	return nil
}
