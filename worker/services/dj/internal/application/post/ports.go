package post

import (
	"context"

	domainllm "cor-dj/internal/domain/llm"
	domain "cor-dj/internal/domain/post"
)

type PostRecord struct {
	EventID    string
	StrategyID string
	Post       domain.Post
	Status     string
}

type PostRepository interface {
	FindByEventID(
		ctx context.Context,
		eventID string,
	) (*PostRecord, error)

	SaveGenerated(
		ctx context.Context,
		eventID string,
		strategyID string,
		post domain.Post,
	) (*PostRecord, error)

	MarkPublished(
		ctx context.Context,
		eventID string,
	) error
}

const (
	PostStatusGenerated = "GENERATED"
	PostStatusPublished = "PUBLISHED"
)

type PostGenerator interface {
	Generate(ctx context.Context, request PostRequest) (domain.Post, error)
}

type PostPublisher interface {
	Publish(ctx context.Context, requestID string, post domain.Post) error
}

type PostFailurePublisher interface {
	PublishFailure(
		ctx context.Context,
		response domainllm.FailureResponse,
	) error
}
