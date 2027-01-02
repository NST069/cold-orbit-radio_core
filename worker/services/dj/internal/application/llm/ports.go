package llm

import (
	"context"
	"time"
)

type AvailabilityStore interface {
	IsManuallyDisabled(ctx context.Context) (bool, error)

	CooldownRemaining(
		ctx context.Context,
	) (remaining time.Duration, active bool, err error)

	ActivateCooldown(
		ctx context.Context,
		duration time.Duration,
		reason string,
	) error
}
