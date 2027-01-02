package llm

import (
	"context"
	"errors"
	"fmt"
	"time"

	domain "cor-dj/internal/domain/llm"
)

type Gate struct {
	enabled  bool
	cooldown time.Duration
	store    AvailabilityStore
}

func NewGate(
	enabled bool,
	cooldown time.Duration,
	store AvailabilityStore,
) *Gate {
	return &Gate{
		enabled:  enabled,
		cooldown: cooldown,
		store:    store,
	}
}

// Check возвращает failure, если генерация сейчас запрещена.
// nil failure означает, что можно обращаться к LLM.
func (g *Gate) Check(
	ctx context.Context,
) (*domain.Failure, *int64, error) {
	if !g.enabled {
		return &domain.Failure{
			Type:    domain.FailureTypeDisabled,
			Code:    domain.FailureCodeDisabled,
			Message: "LLM generation is disabled by configuration",
		}, nil, nil
	}

	manualDisabled, err := g.store.IsManuallyDisabled(ctx)
	if err != nil {
		return nil, nil, fmt.Errorf("check manual LLM state: %w", err)
	}

	if manualDisabled {
		return &domain.Failure{
			Type:    domain.FailureTypeDisabled,
			Code:    domain.FailureCodeManual,
			Message: "LLM generation is manually disabled",
		}, nil, nil
	}

	remaining, active, err := g.store.CooldownRemaining(ctx)
	if err != nil {
		return nil, nil, fmt.Errorf("check LLM cooldown: %w", err)
	}

	if active {
		var retryAt *time.Time

		if remaining > 0 {
			value := time.Now().Add(remaining).UTC()
			retryAt = &value
		}

		var retryAtValue = retryAt.UnixMilli()

		return &domain.Failure{
			Type:    domain.FailureTypeRateLimit,
			Code:    domain.FailureCodeRateLimit,
			Message: "LLM provider quota cooldown is active",
		}, &retryAtValue, nil
	}

	return nil, nil, nil
}

// HandleGenerationError классифицирует ошибку генерации.
// Для HTTP 429 активирует общий Redis cooldown.
func (g *Gate) HandleGenerationError(
	ctx context.Context,
	err error,
) (domain.Failure, *int64, error) {
	var providerErr *domain.ProviderError

	if errors.As(err, &providerErr) {
		if providerErr.IsRateLimit() {
			if err := g.store.ActivateCooldown(
				ctx,
				g.cooldown,
				providerErr.Code,
			); err != nil {
				return domain.Failure{}, nil, fmt.Errorf(
					"activate LLM cooldown: %w",
					err,
				)
			}

			retryAtValue := time.Now().Add(g.cooldown).UTC().UnixMilli()

			return domain.Failure{
				Type:    domain.FailureTypeRateLimit,
				Code:    domain.FailureCodeRateLimit,
				Message: "LLM provider quota exceeded",
			}, &retryAtValue, nil
		}

		return domain.Failure{
			Type:    domain.FailureTypeProvider,
			Code:    domain.FailureCodeProvider,
			Message: "LLM provider request failed",
		}, nil, nil
	}

	return domain.Failure{
		Type:    domain.FailureTypeGeneration,
		Code:    domain.FailureCodeGeneration,
		Message: "Generation failed",
	}, nil, nil
}
