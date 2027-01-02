package redisclient

import (
	"context"
	"encoding/json"
	"fmt"
	"time"

	domainllm "cor-dj/internal/domain/llm"
	domain "cor-dj/internal/domain/post"

	goredis "github.com/redis/go-redis/v9"
)

const (
	postGeneratedEvent = "DJ_POST_GENERATED"
	postFailedEvent    = "DJ_POST_FAILED"
)

type PostPublisher struct {
	client         *goredis.Client
	stream         string
	responseStream string
}

func NewPostPublisher(
	client *goredis.Client,
	stream string,
	responseStream string,
) *PostPublisher {
	return &PostPublisher{
		client:         client,
		stream:         stream,
		responseStream: responseStream,
	}
}

func (p *PostPublisher) Publish(
	ctx context.Context,
	requestID string,
	post domain.Post,
) error {
	notificationPayload := struct {
		RequestID string      `json:"requestId"`
		Post      domain.Post `json:"post"`
	}{
		RequestID: requestID,
		Post:      post,
	}

	encodedNotificationPayload, err := json.Marshal(notificationPayload)
	if err != nil {
		return fmt.Errorf("encode generated post: %w", err)
	}

	rotationPayload := struct {
		RequestID string `json:"requestId"`
		Status    string `json:"status"`
	}{
		RequestID: requestID,
		Status:    "ok",
	}

	encodedRotationPayload, err := json.Marshal(rotationPayload)
	if err != nil {
		return fmt.Errorf("encode generated post response: %w", err)
	}

	now := time.Now()

	notificationEvent := map[string]interface{}{
		"eventId":   requestID,
		"type":      postGeneratedEvent,
		"payload":   string(encodedNotificationPayload),
		"createdAt": now.Unix(),
		"expiresAt": now.Unix() + 600,
	}

	rotationEvent := map[string]interface{}{
		"eventId":   requestID,
		"type":      postGeneratedEvent,
		"payload":   string(encodedRotationPayload),
		"createdAt": now.Unix(),
		"expiresAt": now.Unix() + 600,
	}

	_, err = p.client.TxPipelined(ctx, func(pipe goredis.Pipeliner) error {
		pipe.XAdd(ctx, &goredis.XAddArgs{
			Stream: p.stream,
			Values: notificationEvent,
		})

		pipe.XAdd(ctx, &goredis.XAddArgs{
			Stream: p.responseStream,
			Values: rotationEvent,
		})

		return nil
	})
	if err != nil {
		return fmt.Errorf("publish generated post events: %w", err)
	}

	return nil
}

func (p *PostPublisher) PublishFailure(
	ctx context.Context,
	response domainllm.FailureResponse,
) error {
	payload, err := json.Marshal(response)
	if err != nil {
		return fmt.Errorf("marshal post failure payload: %w", err)
	}

	event := map[string]interface{}{
		"eventId":   response.RequestID,
		"type":      postFailedEvent,
		"payload":   string(payload),
		"createdAt": time.Now().Unix(),
		"expiresAt": int64(-1),
	}

	if err := p.client.XAdd(ctx, &goredis.XAddArgs{
		Stream: p.responseStream,
		Values: event,
	}).Err(); err != nil {
		return fmt.Errorf("publish post failure: %w", err)
	}

	return nil
}
