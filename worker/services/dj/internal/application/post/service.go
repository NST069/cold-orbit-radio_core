package post

import (
	"context"
	"fmt"
	"log/slog"
	"strings"

	"github.com/google/uuid"
)

type Service struct {
	generator  PostGenerator
	publisher  PostPublisher
	repository PostRepository
	logger     *slog.Logger
}

func NewService(
	generator PostGenerator,
	publisher PostPublisher,
	repository PostRepository,
	logger *slog.Logger,
) *Service {
	return &Service{
		generator:  generator,
		publisher:  publisher,
		repository: repository,
		logger:     logger,
	}
}

func (s *Service) HandleStrategyStarted(
	ctx context.Context,
	request PostRequest,
) error {
	if err := validateRequest(request); err != nil {
		s.logger.Error("validate post request error",
			"requestId", request.RequestID,
			"error", err,
		)
		return fmt.Errorf("validate post request: %w", err)
	}

	s.logger.Info(
		"strategy change post processing started",
		"event_id", request.RequestID,
		"strategy_id", request.StrategyID,
	)

	record, err := s.repository.FindByEventID(ctx, request.RequestID)
	if err != nil {
		s.logger.Error("find existing post error",
			"requestId", request.RequestID,
			"error", err,
		)
		return fmt.Errorf("find existing post: %w", err)
	}

	if record == nil {
		generated, err := s.generator.Generate(ctx, request)
		s.logger.Info("post generation finished", "event_id", request.RequestID)

		if err != nil {
			s.logger.Error("generate post error",
				"requestId", request.RequestID,
				"error", err,
			)
			return fmt.Errorf("generate post: %w", err)
		}
		s.logger.Info("post generated", "post_id", generated.ID)

		if err := generated.Validate(); err != nil {
			s.logger.Error("validate generated post error",
				"requestId", request.RequestID,
				"error", err,
			)
			return fmt.Errorf("validate generated post: %w", err)
		}

		s.logger.Info("saving generated post", "event_id", request.RequestID)
		record, err = s.repository.SaveGenerated(
			ctx,
			request.RequestID,
			request.StrategyID,
			generated,
		)
		if err != nil {
			s.logger.Error("save generated post error",
				"requestId", request.RequestID,
				"error", err,
			)
			return fmt.Errorf("save generated post: %w", err)
		}
	}

	if record.Status == PostStatusPublished {
		s.logger.Info(
			"post already published",
			"event_id", request.RequestID,
			"post_id", record.Post.ID,
		)
		return nil
	}

	s.logger.Info("publishing generated post", "event_id", request.RequestID)
	if err := s.publisher.Publish(
		ctx,
		request.RequestID,
		record.Post,
	); err != nil {
		s.logger.Error("publish generated post error",
			"requestId", request.RequestID,
			"error", err,
		)
		return fmt.Errorf("publish generated post: %w", err)
	}

	if record.Status != PostStatusGenerated {
		s.logger.Error("generate post error",
			"requestId", request.RequestID,
			"error", err,
		)
		return fmt.Errorf(
			"unexpected post status: %s",
			record.Status,
		)
	}

	if err := s.repository.MarkPublished(ctx, request.RequestID); err != nil {
		s.logger.Error("mark post as published error",
			"requestId", request.RequestID,
			"error", err,
		)
		return fmt.Errorf("mark post as published: %w", err)
	}

	s.logger.Info(
		"strategy change post published",
		"event_id", request.RequestID,
		"post_id", record.Post.ID,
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
