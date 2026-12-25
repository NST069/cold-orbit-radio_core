package redisclient

import (
	"context"
	"encoding/json"
	"fmt"
	"time"

	"github.com/redis/go-redis/v9"

	app "cor-dj/internal/application/strategy"
	domain "cor-dj/internal/domain/strategy"
)

const (
	strategyGeneratedEvent = "DJ_STRATEGY_GENERATED"
)

type StrategyPublisher struct {
	client *redis.Client
	stream string
}

func NewStrategyPublisher(
	client *redis.Client,
	stream string,
) *StrategyPublisher {
	return &StrategyPublisher{
		client: client,
		stream: stream,
	}
}

func (p *StrategyPublisher) Publish(
	ctx context.Context,
	requestID string,
	strategy domain.Strategy,
) error {
	payload := struct {
		RequestID string          `json:"requestId"`
		Strategy  domain.Strategy `json:"strategy"`
	}{
		RequestID: requestID,
		Strategy:  strategy,
	}

	encodedPayload, err := json.Marshal(payload)
	if err != nil {
		return fmt.Errorf("marshal strategy event payload: %w", err)
	}

	event := map[string]interface{}{
		"eventId":   requestID,
		"type":      strategyGeneratedEvent,
		"payload":   string(encodedPayload),
		"createdAt": time.Now().Unix(),
		"expiresAt": int64(-1),
	}

	if err := p.client.XAdd(ctx, &redis.XAddArgs{
		Stream: p.stream,
		Values: event,
	}).Err(); err != nil {
		return fmt.Errorf("publish strategy event: %w", err)
	}

	return nil
}

var _ app.StrategyPublisher = (*StrategyPublisher)(nil)
