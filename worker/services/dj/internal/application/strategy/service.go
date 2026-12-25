package strategy

import (
	"context"
	domain "cor-dj/internal/domain/strategy"
	redisstreams "cor-dj/internal/transport/redis_streams"
	"fmt"
	"log/slog"
	"strings"

	"github.com/google/uuid"
)

type Service struct {
	generator  StrategyGenerator
	publisher  StrategyPublisher
	repository StrategyRequestRepository
	logger     *slog.Logger
}

func NewService(
	generator StrategyGenerator,
	publisher StrategyPublisher,
	repository StrategyRequestRepository,
	logger *slog.Logger,
) *Service {
	return &Service{
		generator:  generator,
		publisher:  publisher,
		repository: repository,
		logger:     logger,
	}
}

func (s *Service) HandleRequest(
	ctx context.Context,
	request StrategyRequest,
) error {

	s.logger.Info("Got request:", "request_id", request.RequestID)

	if err := validateRequest(request); err != nil {
		s.logger.Error("request validation failed",
			"request_id", request.RequestID,
			"error", err,
		)
		return fmt.Errorf("validate strategy request: %w", err)
	}

	record, err := s.repository.FindByRequestID(ctx, request.RequestID)
	if err != nil {
		s.logger.Error("finding strategy failed",
			"request_id", request.RequestID,
			"error", err,
		)
		return fmt.Errorf("find strategy request: %w", err)
	}

	if record != nil && record.Status == domain.RequestStatusCompleted {
		if record.Strategy == nil {
			s.logger.Error("completed strategy request has no strategy",
				"request_id", request.RequestID,
				"error", err,
			)
			return fmt.Errorf("completed strategy request has no strategy")
		}

		s.logger.Info("found record",
			"request_id", request.RequestID,
			"strategy_id", record.Strategy.ID,
		)
		return s.publisher.Publish(ctx, request.RequestID, *record.Strategy)
	}

	generated, err := s.generator.Generate(ctx, request)
	if err != nil {
		s.logger.Error("strategy generation failed",
			"request_id", request.RequestID,
			"error", err,
		)
		return fmt.Errorf("generate strategy: %w", err)
	}

	if err := generated.Validate(); err != nil {
		s.logger.Error("generated strategy validation failed",
			"request_id", request.RequestID,
			"error", err,
		)
		return fmt.Errorf("validate generated strategy: %w", err)
	}

	s.logger.Info("strategy generated",
		"request_id", request.RequestID,
		"strategy_id", generated.ID,
	)

	if err := s.repository.SaveCompleted(
		ctx,
		request.RequestID,
		generated,
	); err != nil {
		s.logger.Error("generated strategy saving failed",
			"request_id", request.RequestID,
			"error", err,
		)
		return fmt.Errorf("save generated strategy: %w", err)
	}

	s.logger.Info("strategy saved",
		"request_id", request.RequestID,
		"strategy_id", generated.ID,
	)

	// Перечитываем запись: при конкурентной обработке
	// другой экземпляр мог сохранить результат первым.
	record, err = s.repository.FindByRequestID(ctx, request.RequestID)
	if err != nil {
		s.logger.Error("find saved strategy failed",
			"request_id", request.RequestID,
			"error", err,
		)
		return fmt.Errorf("find saved strategy: %w", err)
	}

	if record == nil || record.Status != domain.RequestStatusCompleted ||
		record.Strategy == nil {
		s.logger.Error("saved strategy request is incomplete",
			"request_id", request.RequestID,
			"error", err,
		)
		return fmt.Errorf("saved strategy request is incomplete")
	}

	if err := s.publisher.Publish(
		ctx,
		request.RequestID,
		*record.Strategy,
	); err != nil {
		s.logger.Error("publish generated strategy failed",
			"request_id", request.RequestID,
			"error", err,
		)
		return fmt.Errorf("publish generated strategy: %w", err)
	}

	s.logger.Info("strategy published",
		"request_id", request.RequestID,
		"strategy_id", record.Strategy.ID,
	)

	return nil
}

func validateRequest(request StrategyRequest) error {
	if strings.TrimSpace(request.RequestID) == "" {
		return fmt.Errorf("%w: requestId is required", redisstreams.ErrInvalidEvent)
	}

	if _, err := uuid.Parse(request.RequestID); err != nil {
		return fmt.Errorf("%w: requestId must be a valid UUID", ErrInvalidRequest)
	}

	if request.Context.CurrentStrategy != nil {
		current := request.Context.CurrentStrategy

		if strings.TrimSpace(current.StrategyID) == "" {
			return fmt.Errorf(
				"%w: currentStrategy.strategyId is required",
				redisstreams.ErrInvalidEvent,
			)
		}

		if current.TracksRemaining < 0 {
			return fmt.Errorf(
				"%w: currentStrategy.tracksRemaining cannot be negative",
				redisstreams.ErrInvalidEvent,
			)
		}
	}

	return nil
}
