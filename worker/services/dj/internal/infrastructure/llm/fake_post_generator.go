package llm

import (
	"context"

	app "cor-dj/internal/application/post"
	domain "cor-dj/internal/domain/post"

	"github.com/google/uuid"
)

type FakePostGenerator struct{}

func NewFakePostGenerator() *FakePostGenerator {
	return &FakePostGenerator{}
}

func (g *FakePostGenerator) Generate(
	ctx context.Context,
	request app.PostRequest,
) (domain.Post, error) {
	return domain.Post{
		ID:   uuid.NewString(),
		Type: domain.TypeMoodChange,
		Content: "Настроение эфира меняется. " +
			"Теперь звучит " + request.TrackArtist +
			" — " + request.TrackTitle + ".",
	}, nil
}
