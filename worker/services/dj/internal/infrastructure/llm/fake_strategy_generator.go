package llm

import (
	"context"

	app "cor-dj/internal/application/strategy"
	domain "cor-dj/internal/domain/strategy"

	"github.com/google/uuid"
)

type FakeStrategyGenerator struct{}

func NewFakeStrategyGenerator() *FakeStrategyGenerator {
	return &FakeStrategyGenerator{}
}

func (g *FakeStrategyGenerator) Generate(
	ctx context.Context,
	request app.StrategyRequest,
) (domain.Strategy, error) {
	return domain.Strategy{
		ID:             uuid.NewString(),
		Name:           "Dark Driving Synthwave",
		Description:    "Dark atmospheric sound with steady driving rhythm",
		ValidForTracks: 10,
		Filters: domain.Filters{
			BPM: &domain.Range{
				Min: 100,
				Max: 155,
			},
			Danceability: &domain.Range{
				Min: 1.0,
				Max: 1.4,
			},
			IntegratedLoudness: &domain.Range{
				Min: -14,
				Max: -5,
			},
			Brightness: &domain.Range{
				Min: 1100,
				Max: 3000,
			},
			BassRatio: &domain.Range{
				Min: 0.35,
				Max: 0.8,
			},
			OnsetRate: &domain.Range{
				Min: 1.8,
				Max: 5.0,
			},
		},
	}, nil
}

var _ app.StrategyGenerator = (*FakeStrategyGenerator)(nil)
