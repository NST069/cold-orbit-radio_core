package strategy

import (
	"context"
	"time"

	domain "cor-dj/internal/domain/strategy"
)

type StrategyGenerator interface {
	Generate(
		ctx context.Context,
		request StrategyRequest,
	) (domain.Strategy, error)
}

type StrategyPublisher interface {
	Publish(
		ctx context.Context,
		requestID string,
		strategy domain.Strategy,
	) error
}

type StrategyHistoryEntry struct {
	EventID   string
	Strategy  domain.Strategy
	StartedAt time.Time
	TrackID   string
	Artist    string
	Title     string
	Album     string
}

type StrategyRequestRepository interface {
	FindByRequestID(
		ctx context.Context,
		requestID string,
	) (*domain.StrategyRequestRecord, error)

	SaveCompleted(
		ctx context.Context,
		requestID string,
		strategy domain.Strategy,
	) error

	FindByStrategyID(
		ctx context.Context,
		strategyID string,
	) (*domain.Strategy, error)
}

type StrategyHistoryRepository interface {
	SaveStarted(ctx context.Context, entry StrategyHistoryEntry) (bool, error)
	FindLatest(ctx context.Context) (*StrategyHistoryEntry, error)
	FindLatestExcept(ctx context.Context, eventID string) (*StrategyHistoryEntry, error)
}
