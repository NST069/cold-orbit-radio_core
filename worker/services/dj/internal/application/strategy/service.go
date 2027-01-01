package strategy

import (
	"context"
	domain "cor-dj/internal/domain/strategy"
	redisstreams "cor-dj/internal/transport/redis_streams"
	"fmt"
	"log/slog"
	"strings"
	"time"

	llmapp "cor-dj/internal/application/llm"
	domainllm "cor-dj/internal/domain/llm"

	"github.com/google/uuid"
)

type Service struct {
	generator        StrategyGenerator
	publisher        StrategyPublisher
	failurePublisher StrategyFailurePublisher
	repository       StrategyRequestRepository
	gate             *llmapp.Gate
	logger           *slog.Logger
}

func NewService(
	generator StrategyGenerator,
	publisher StrategyPublisher,
	failurePublisher StrategyFailurePublisher,
	repository StrategyRequestRepository,
	gate *llmapp.Gate,
	logger *slog.Logger,
) *Service {
	return &Service{
		generator:        generator,
		publisher:        publisher,
		failurePublisher: failurePublisher,
		repository:       repository,
		gate:             gate,
		logger:           logger,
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

	failure, retryAt, err := s.gate.Check(ctx)
	if err != nil {
		return fmt.Errorf("check LLM availability: %w", err)
	}

	if failure != nil {
		return s.publishFailure(
			ctx,
			request.RequestID,
			*failure,
			retryAt,
		)
	}

	generated, err := s.generator.Generate(ctx, request)
	if err != nil {
		s.logger.Error(
			"strategy generation failed",
			"request_id", request.RequestID,
			"error", err,
		)

		failure, retryAt, gateErr := s.gate.HandleGenerationError(ctx, err)
		if gateErr != nil {
			return fmt.Errorf("handle strategy generation failure: %w", gateErr)
		}

		return s.publishFailure(
			ctx,
			request.RequestID,
			failure,
			retryAt,
		)
	}

	if err := generated.Validate(); err != nil {
		s.logger.Error(
			"generated strategy validation failed",
			"request_id", request.RequestID,
			"error", err,
		)

		failure, retryAt, gateErr := s.gate.HandleGenerationError(ctx, err)
		if gateErr != nil {
			return fmt.Errorf("handle strategy validation failure: %w", gateErr)
		}

		return s.publishFailure(
			ctx,
			request.RequestID,
			failure,
			retryAt,
		)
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

func (s *Service) publishFailure(
	ctx context.Context,
	requestID string,
	failure domainllm.Failure,
	retryAt *time.Time,
) error {
	response := domainllm.FailureResponse{
		RequestID: requestID,
		Error:     failure,
		RetryAt:   retryAt,
	}

	if err := s.failurePublisher.PublishFailure(ctx, response); err != nil {
		return fmt.Errorf("publish strategy failure: %w", err)
	}

	s.logger.Warn(
		"strategy generation rejected",
		"request_id", requestID,
		"error_type", failure.Type,
		"error_code", failure.Code,
		"retry_at", retryAt,
	)

	return nil
}
