package llm

import (
	"context"
	"encoding/json"
	"fmt"
	"log/slog"
	"strings"

	app "cor-dj/internal/application/strategy"
	domain "cor-dj/internal/domain/strategy"

	"github.com/google/uuid"
)

type strategyResponse struct {
	Name           string         `json:"name"`
	Description    string         `json:"description"`
	ValidForTracks int            `json:"validForTracks"`
	Mood           domain.Mood    `json:"mood"`
	Filters        domain.Filters `json:"filters"`
}

type StrategyGenerator struct {
	client               *Client
	statisticsRepository app.LibraryStatisticsRepository
	logger               *slog.Logger
}

func NewStrategyGenerator(
	client *Client,
	statisticsRepository app.LibraryStatisticsRepository,
	logger *slog.Logger,
) *StrategyGenerator {
	return &StrategyGenerator{
		client:               client,
		statisticsRepository: statisticsRepository,
		logger:               logger,
	}
}

func (g *StrategyGenerator) Generate(
	ctx context.Context,
	request app.StrategyRequest,
) (domain.Strategy, error) {
	input, err := json.Marshal(request)
	if err != nil {
		return domain.Strategy{}, fmt.Errorf(
			"marshal strategy context: %w",
			err,
		)
	}

	statistics, err := g.statisticsRepository.Find(ctx)
	if err != nil {
		return domain.Strategy{}, fmt.Errorf("load library statistics: %w", err)
	}

	if statistics == nil {
		return domain.Strategy{}, fmt.Errorf("library statistics not found")
	}

	prompt, err := renderPrompt(
		"strategy.tmpl",
		newStrategyPromptData(*statistics),
	)
	if err != nil {
		return domain.Strategy{}, fmt.Errorf("render strategy prompt: %w", err)
	}

	personality, err := loadPrompt("personality.md")
	if err != nil {
		return domain.Strategy{}, fmt.Errorf("load DJ personality: %w", err)
	}

	strategySystemPrompt := personality + "\n\n" + prompt

	g.logger.Info(
		"sending strategy prompt",
		"system_prompt", strategySystemPrompt,
	)

	content, err := g.client.Complete(
		ctx,
		[]chatMessage{
			{
				Role:    "system",
				Content: strategySystemPrompt,
			},
			{
				Role:    "user",
				Content: string(input),
			},
		},
		0.7,
		1500,
	)
	if err != nil {
		return domain.Strategy{}, fmt.Errorf(
			"generate strategy with LLM: %w",
			err,
		)
	}

	var generated strategyResponse
	if err := json.Unmarshal([]byte(content), &generated); err != nil {
		return domain.Strategy{}, fmt.Errorf(
			"decode generated strategy: %w",
			err,
		)
	}

	strategy := domain.Strategy{
		ID:             uuid.NewString(),
		Name:           strings.TrimSpace(generated.Name),
		Description:    strings.TrimSpace(generated.Description),
		ValidForTracks: generated.ValidForTracks,
		Mood:           generated.Mood,
		Filters:        generated.Filters,
	}

	if err := strategy.Validate(); err != nil {
		return domain.Strategy{}, fmt.Errorf(
			"validate generated strategy: %w",
			err,
		)
	}

	return strategy, nil
}

var _ app.StrategyGenerator = (*StrategyGenerator)(nil)
