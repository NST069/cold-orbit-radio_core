package post

import (
	"context"
	"fmt"
	"log/slog"
	"strings"

	"github.com/google/uuid"
)

type Service struct {
	generator PostGenerator
	publisher PostPublisher
	logger    *slog.Logger
}

func NewService(
	generator PostGenerator,
	publisher PostPublisher,
	logger *slog.Logger,
) *Service {
	return &Service{
		generator: generator,
		publisher: publisher,
		logger:    logger,
	}
}

func (s *Service) HandleMoodChanged(
	ctx context.Context,
	request PostRequest,
) error {
	if err := validateRequest(request); err != nil {
		s.logger.Error("request validation failed",
			"request_id", request.RequestID,
			"error", err,
		)
		return fmt.Errorf("validate post request: %w", err)
	}

	s.logger.Info(
		"mood change post generation started",
		"request_id", request.RequestID,
		"strategy_id", request.StrategyID,
	)

	generated, err := s.generator.Generate(ctx, request)
	if err != nil {
		s.logger.Error("post generation failed",
			"request_id", request.RequestID,
			"error", err,
		)
		return fmt.Errorf("generate post: %w", err)
	}

	if err := generated.Validate(); err != nil {
		s.logger.Error("post validation failed",
			"request_id", request.RequestID,
			"error", err,
		)
		return fmt.Errorf("validate generated post: %w", err)
	}

	if err := s.publisher.Publish(ctx, request.RequestID, generated); err != nil {
		s.logger.Error("publish generated post failed",
			"request_id", request.RequestID,
			"error", err,
		)
		return fmt.Errorf("publish generated post: %w", err)
	}

	s.logger.Info(
		"mood change post generated",
		"request_id", request.RequestID,
		"post_id", generated.ID,
	)

	return nil
}

func validateRequest(request PostRequest) error {
	if _, err := uuid.Parse(request.RequestID); err != nil {
		return fmt.Errorf(
			"%w: requestId must be a valid UUID",
			ErrInvalidRequest,
		)
	}

	if _, err := uuid.Parse(request.StrategyID); err != nil {
		return fmt.Errorf(
			"%w: strategyId must be a valid UUID",
			ErrInvalidRequest,
		)
	}

	if strings.TrimSpace(request.StrategyName) == "" {
		return fmt.Errorf(
			"%w: strategyName is required",
			ErrInvalidRequest,
		)
	}

	if strings.TrimSpace(request.Description) == "" {
		return fmt.Errorf(
			"%w: description is required",
			ErrInvalidRequest,
		)
	}

	return nil
}
