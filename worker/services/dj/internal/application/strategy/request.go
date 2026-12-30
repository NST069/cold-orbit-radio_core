package strategy

import domain "cor-dj/internal/domain/strategy"

type StrategyRequest struct {
	RequestID string         `json:"requestId"`
	Context   RequestContext `json:"context"`
}

type RequestContext struct {
	CurrentStrategy *CurrentStrategy          `json:"currentStrategy,omitempty"`
	RecentTracks    []TrackMetrics            `json:"recentTracks,omitempty"`
	LibraryStats    *domain.LibraryStatistics `json:"libraryStats,omitempty"`
}

type CurrentStrategy struct {
	StrategyID      string `json:"strategyId"`
	TracksRemaining int    `json:"tracksRemaining"`
}

type TrackMetrics struct {
	BPM                float64 `json:"bpm"`
	Danceability       float64 `json:"danceability"`
	IntegratedLoudness float64 `json:"integratedLoudness"`
	LoudnessRange      float64 `json:"loudnessRange"`
	DynamicComplexity  float64 `json:"dynamicComplexity"`
	Brightness         float64 `json:"brightness"`
	BassRatio          float64 `json:"bassRatio"`
	OnsetRate          float64 `json:"onsetRate"`
}
