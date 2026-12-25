package post

import (
	"context"
	domain "cor-dj/internal/domain/post"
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

	var generated domain.Post

	if record == nil {
		generated, err = s.generator.Generate(ctx, request)
		if err != nil {
			s.logger.Error("generate post error",
				"requestId", request.RequestID,
				"error", err,
			)
			return fmt.Errorf("generate post: %w", err)
		}

		if err := generated.Validate(); err != nil {
			return fmt.Errorf("validate generated post: %w", err)
		}

		record, err = s.repository.SaveGenerated(
			ctx,
			request.RequestID,
			request.StrategyID,
			generated,
		)
		if err != nil {
			return fmt.Errorf("save generated post: %w", err)
		}
	} else {
		if record.Status != PostStatusGenerated {
			return fmt.Errorf(
				"unexpected post status: %s",
				record.Status,
			)
		}

		generated = record.Post
		generated.Kind = 1
		generated.Tags = buildTags(request)
	}

	s.logger.Info("publishing generated post",
		"event_id", request.RequestID,
		"post_id", generated.ID,
		"kind", generated.Kind,
		"tags", generated.Tags,
	)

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
		generated,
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
