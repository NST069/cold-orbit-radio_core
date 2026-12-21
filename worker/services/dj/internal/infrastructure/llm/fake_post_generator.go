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
		Content: "В эфире становится темнее. " +
			"Уходим в сторону холодного синтезаторного звучания, " +
			"плотного баса и ровного движения. " +
			"Сегодня ночь явно на нашей стороне.",
	}, nil
}

var _ app.PostGenerator = (*FakePostGenerator)(nil)
