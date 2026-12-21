package llm

import (
	"context"

	app "cor-dj/internal/application/strategy"
	domain "cor-dj/internal/domain/strategy"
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
		ID:             "fake-strategy-001",
		Name:           "Dark Driving Synthwave",
		Description:    "Dark atmospheric sound with steady driving rhythm",
		ValidForTracks: 12,
		Filters: domain.Filters{
			BPM: &domain.Range{
				Min: 105,
				Max: 130,
			},
			Danceability: &domain.Range{
				Min: 0.55,
				Max: 0.85,
			},
			IntegratedLoudness: &domain.Range{
				Min: -12,
				Max: -7,
			},
			Brightness: &domain.Range{
				Min: 0.15,
				Max: 0.45,
			},
			BassRatio: &domain.Range{
				Min: 0.5,
				Max: 0.8,
			},
			OnsetRate: &domain.Range{
				Min: 1.5,
				Max: 3.0,
			},
		},
	}, nil
}

var _ app.StrategyGenerator = (*FakeStrategyGenerator)(nil)
