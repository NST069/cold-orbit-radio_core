package post

import (
	"context"

	domain "cor-dj/internal/domain/post"
)

type PostGenerator interface {
	Generate(ctx context.Context, request PostRequest) (domain.Post, error)
}

type PostPublisher interface {
	Publish(ctx context.Context, requestID string, post domain.Post) error
}
