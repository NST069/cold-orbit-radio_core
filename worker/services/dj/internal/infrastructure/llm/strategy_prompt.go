package llm

import (
	"cor-dj/internal/domain/strategy"
)

type strategyPromptData struct {
	AvailableMoods []strategy.Mood
	MinTracks      int
	MaxTracks      int
	Features       []audioFeatureDescription
	LibraryStats   strategy.LibraryStatistics
}

type audioFeatureDescription struct {
	Name        string
	Description string
}

func newStrategyPromptData(
	statistics strategy.LibraryStatistics,
) strategyPromptData {
	return strategyPromptData{
		AvailableMoods: strategy.AvailableMoods(),
		MinTracks:      6,
		MaxTracks:      12,
		LibraryStats:   statistics,
		Features: []audioFeatureDescription{
			{
				Name:        "bpm",
				Description: "Tempo in beats per minute.",
			},
			{
				Name:        "danceability",
				Description: "Essentia danceability feature. Use supplied values directly.",
			},
			{
				Name:        "integratedLoudness",
				Description: "Integrated audio loudness.",
			},
			{
				Name:        "loudnessRange",
				Description: "Variation in perceived loudness.",
			},
			{
				Name:        "dynamicComplexity",
				Description: "Dynamic variation and complexity.",
			},
			{
				Name:        "brightness",
				Description: "Spectral brightness.",
			},
			{
				Name:        "bassRatio",
				Description: "Proportion of low-frequency energy.",
			},
			{
				Name:        "onsetRate",
				Description: "Frequency of detected musical onsets.",
			},
		},
	}
}
