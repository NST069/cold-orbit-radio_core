package post

import (
	"context"
	domain "cor-dj/internal/domain/post"
	"fmt"
	"log/slog"
	"strings"

	llmapp "cor-dj/internal/application/llm"
	domainllm "cor-dj/internal/domain/llm"

	"github.com/google/uuid"
)

type Service struct {
	generator        PostGenerator
	publisher        PostPublisher
	failurePublisher PostFailurePublisher
	repository       PostRepository
	gate             *llmapp.Gate
	logger           *slog.Logger
}

func NewService(
	generator PostGenerator,
	publisher PostPublisher,
	failurePublisher PostFailurePublisher,
	repository PostRepository,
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

func (s *Service) HandleStrategyStarted(
	ctx context.Context,
	request PostRequest,
) error {
	if err := validateRequest(request); err != nil {
		s.logger.Error("validate post request error",
			"event_id", request.EventID,
			"request_id", request.RequestID,
			"error", err,
		)

		failure := domainllm.Failure{
			Type:    "INVALID_REQUEST",
			Code:    "invalid_post_request",
			Message: err.Error(),
		}

		return s.publishFailure(
			ctx,
			request.RequestID,
			failure,
			nil,
		)
	}

	s.logger.Info(
		"strategy change post processing started",
		"event_id", request.EventID,
		"request_id", request.RequestID,
		"strategy_id", request.StrategyID,
	)

	record, err := s.repository.FindByEventID(ctx, request.EventID)
	if err != nil {
		s.logger.Error("find existing post error",
			"event_id", request.EventID,
			"request_id", request.RequestID,
			"error", err,
		)
		return fmt.Errorf("find existing post: %w", err)
	}

	var generated domain.Post

	if record == nil {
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

		generated, err = s.generator.Generate(ctx, request)
		if err != nil {
			s.logger.Error(
				"generate post error",
				"event_id", request.EventID,
				"request_id", request.RequestID,
				"error", err,
			)

			failure, retryAt, gateErr := s.gate.HandleGenerationError(ctx, err)
			if gateErr != nil {
				return fmt.Errorf("handle post generation failure: %w", gateErr)
			}

			return s.publishFailure(
				ctx,
				request.RequestID,
				failure,
				retryAt,
			)
		}

		if err := generated.Validate(); err != nil {
			failure, retryAt, gateErr := s.gate.HandleGenerationError(ctx, err)
			if gateErr != nil {
				return fmt.Errorf("handle post validation failure: %w", gateErr)
			}

			return s.publishFailure(
				ctx,
				request.RequestID,
				failure,
				retryAt,
			)
		}

		record, err = s.repository.SaveGenerated(
			ctx,
			request.EventID,
			request.StrategyID,
			generated,
		)
		if err != nil {
			return fmt.Errorf("save generated post: %w", err)
		}
	} else {
		switch record.Status {
		case PostStatusGenerated:
			generated = record.Post
			generated.Kind = 1
			generated.Tags = buildTags(request)

		case PostStatusPublished:
			s.logger.Info(
				"post already published",
				"event_id", request.EventID,
				"request_id", request.RequestID,
				"post_id", record.Post.ID,
			)
			return nil

		default:
			return fmt.Errorf(
				"unexpected post status: %s",
				record.Status,
			)
		}
	}

	s.logger.Info("publishing generated post",
		"event_id", request.EventID,
		"request_id", request.RequestID,
		"post_id", generated.ID,
		"kind", generated.Kind,
		"tags", generated.Tags,
	)

	if err := s.publisher.Publish(
		ctx,
		request.RequestID,
		generated,
	); err != nil {
		s.logger.Error("publish generated post error",
			"event_id", request.EventID,
			"request_id", request.RequestID,
			"error", err,
		)
		return fmt.Errorf("publish generated post: %w", err)
	}

	if err := s.repository.MarkPublished(ctx, request.EventID); err != nil {
		s.logger.Error("mark post as published error",
			"event_id", request.EventID,
			"request_id", request.RequestID,
			"error", err,
		)
		return fmt.Errorf("mark post as published: %w", err)
	}

	s.logger.Info(
		"strategy change post published",
		"event_id", request.EventID,
		"request_id", request.RequestID,
		"post_id", record.Post.ID,
	)

	return nil
}

func validateRequest(request PostRequest) error {
	if _, err := uuid.Parse(request.EventID); err != nil {
		return fmt.Errorf(
			"%w: eventId must be a valid UUID",
			ErrInvalidRequest,
		)
	}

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

func buildTags(request PostRequest) [][]string {
	tags := make([][]string, 0, 1)

	artist := strings.TrimSpace(request.TrackArtist)
	title := strings.TrimSpace(request.TrackTitle)

	var track string
	switch {
	case artist != "" && title != "":
		track = artist + " - " + title
	case artist != "":
		track = artist
	case title != "":
		track = title
	default:
		return tags
	}

	return append(tags, []string{"track", track})
}

func (s *Service) Reject(
	ctx context.Context,
	requestID string,
	failure domainllm.Failure,
) error {
	return s.publishFailure(ctx, requestID, failure, nil)
}

func (s *Service) publishFailure(
	ctx context.Context,
	requestID string,
	failure domainllm.Failure,
	retryAt *int64,
) error {
	response := domainllm.FailureResponse{
		RequestID: requestID,
		Error:     failure,
		RetryAt:   retryAt,
	}

	if err := s.failurePublisher.PublishFailure(ctx, response); err != nil {
		return fmt.Errorf("publish post failure: %w", err)
	}

	s.logger.Warn(
		"post generation rejected",
		"request_id", requestID,
		"error_type", failure.Type,
		"error_code", failure.Code,
		"retry_at", retryAt,
	)

	return nil
}
