package redisclient

import (
	"context"
	"encoding/json"
	"fmt"
	"time"

	domain "cor-dj/internal/domain/post"

	goredis "github.com/redis/go-redis/v9"
)

type PostPublisher struct {
	client *goredis.Client
	stream string
}

func NewPostPublisher(
	client *goredis.Client,
	stream string,
) *PostPublisher {
	return &PostPublisher{
		client: client,
		stream: stream,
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
		"type":      "DJ_POST_GENERATED",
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
