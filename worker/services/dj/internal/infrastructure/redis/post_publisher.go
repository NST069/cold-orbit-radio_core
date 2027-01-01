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
	payload := struct {
		RequestID string      `json:"requestId"`
		Post      domain.Post `json:"post"`
	}{
		RequestID: requestID,
		Post:      post,
	}

	encodedPayload, err := json.Marshal(payload)
	if err != nil {
		return fmt.Errorf("encode generated post: %w", err)
	}

	event := map[string]interface{}{
		"eventId":   requestID,
		"type":      postGeneratedEvent,
		"payload":   string(encodedPayload),
		"createdAt": time.Now().Unix(),
		"expiresAt": time.Now().Unix() + 600,
	}

	if err := p.client.XAdd(ctx, &goredis.XAddArgs{
		Stream: p.stream,
		Values: event,
	}).Err(); err != nil {
		return fmt.Errorf("publish generated post: %w", err)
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
