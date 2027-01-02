package redisclient

import (
	"context"
	"fmt"
	"time"

	"github.com/redis/go-redis/v9"
)

const (
	llmManualDisabledKey = "cor:dj:llm:manual-disabled"
	llmCooldownKey       = "cor:dj:llm:cooldown"
)

type LLMAvailabilityStore struct {
	client *redis.Client
}

func NewLLMAvailabilityStore(
	client *redis.Client,
) *LLMAvailabilityStore {
	return &LLMAvailabilityStore{
		client: client,
	}
}

func (s *LLMAvailabilityStore) IsManuallyDisabled(
	ctx context.Context,
) (bool, error) {
	count, err := s.client.Exists(
		ctx,
		llmManualDisabledKey,
	).Result()
	if err != nil {
		return false, fmt.Errorf("check manual disabled key: %w", err)
	}

	return count > 0, nil
}

func (s *LLMAvailabilityStore) CooldownRemaining(
	ctx context.Context,
) (time.Duration, bool, error) {
	ttl, err := s.client.PTTL(ctx, llmCooldownKey).Result()
	if err != nil {
		return 0, false, fmt.Errorf("read LLM cooldown TTL: %w", err)
	}

	switch ttl {
	case -2:
		// Ключ отсутствует.
		return 0, false, nil

	case -1:
		// Ключ существует без TTL. Fail closed.
		return 0, true, nil

	default:
		if ttl <= 0 {
			return 0, false, nil
		}

		return ttl, true, nil
	}
}

func (s *LLMAvailabilityStore) ActivateCooldown(
	ctx context.Context,
	duration time.Duration,
	reason string,
) error {
	if duration <= 0 {
		return fmt.Errorf("LLM cooldown duration must be positive")
	}

	if reason == "" {
		reason = "rate_limit_exceeded"
	}

	if err := s.client.Set(
		ctx,
		llmCooldownKey,
		reason,
		duration,
	).Err(); err != nil {
		return fmt.Errorf("set LLM cooldown: %w", err)
	}

	return nil
}

// Disable устанавливает ручную блокировку без TTL.
func (s *LLMAvailabilityStore) Disable(
	ctx context.Context,
) error {
	if err := s.client.Set(
		ctx,
		llmManualDisabledKey,
		"manual",
		0,
	).Err(); err != nil {
		return fmt.Errorf("disable LLM manually: %w", err)
	}

	return nil
}

// Enable снимает только ручную блокировку.
// Автоматический cooldown не затрагивается.
func (s *LLMAvailabilityStore) Enable(
	ctx context.Context,
) error {
	if err := s.client.Del(
		ctx,
		llmManualDisabledKey,
	).Err(); err != nil {
		return fmt.Errorf("enable LLM manually: %w", err)
	}

	return nil
}

var _ interface {
	IsManuallyDisabled(context.Context) (bool, error)
	CooldownRemaining(context.Context) (time.Duration, bool, error)
	ActivateCooldown(context.Context, time.Duration, string) error
} = (*LLMAvailabilityStore)(nil)
