package redisstreams

import (
	"fmt"
	"strconv"
	"time"

	"github.com/redis/go-redis/v9"
)

type StreamEvent struct {
	EventID   string `json:"eventId"`
	Type      string `json:"type"`
	Payload   string `json:"payload"`
	CreatedAt int64  `json:"createdAt"`
	ExpiresAt int64  `json:"expiresAt"`
}

func DecodeEvent(message redis.XMessage) (StreamEvent, error) {
	event := StreamEvent{
		EventID: getString(message.Values, "eventId"),
		Type:    getString(message.Values, "type"),
		Payload: getString(message.Values, "payload"),
	}

	if event.EventID == "" {
		return StreamEvent{}, fmt.Errorf("missing eventId")
	}

	if event.Type == "" {
		return StreamEvent{}, fmt.Errorf("missing event type")
	}

	if event.Payload == "" {
		return StreamEvent{}, fmt.Errorf("missing payload")
	}

	createdAt, err := strconv.ParseInt(
		getString(message.Values, "createdAt"),
		10,
		64,
	)
	if err != nil {
		return StreamEvent{}, fmt.Errorf("invalid createdAt: %w", err)
	}
	event.CreatedAt = createdAt

	expiresAt, err := strconv.ParseInt(
		getString(message.Values, "expiresAt"),
		10,
		64,
	)
	if err != nil {
		return StreamEvent{}, fmt.Errorf("invalid expiresAt: %w", err)
	}
	event.ExpiresAt = expiresAt

	return event, nil
}

func (e StreamEvent) IsExpired(now time.Time) bool {
	return e.ExpiresAt != -1 && now.Unix() >= e.ExpiresAt
}

func getString(values map[string]interface{}, key string) string {
	value, ok := values[key]
	if !ok {
		return ""
	}

	switch v := value.(type) {
	case string:
		return v
	case []byte:
		return string(v)
	default:
		return ""
	}
}
