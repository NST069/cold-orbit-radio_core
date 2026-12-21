package strategy

import (
	"context"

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
}
