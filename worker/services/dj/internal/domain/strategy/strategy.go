package strategy

import (
	"fmt"
	"math"
	"strings"
)

type Strategy struct {
	ID             string  `json:"strategyId"`
	Name           string  `json:"name"`
	Description    string  `json:"description"`
	ValidForTracks int     `json:"validForTracks"`
	Filters        Filters `json:"filters"`
}

func (s Strategy) Validate() error {
	if strings.TrimSpace(s.ID) == "" {
		return fmt.Errorf("strategy ID is required")
	}

	if strings.TrimSpace(s.Name) == "" {
		return fmt.Errorf("strategy name is required")
	}

	if strings.TrimSpace(s.Description) == "" {
		return fmt.Errorf("strategy description is required")
	}

	if s.ValidForTracks <= 0 {
		return fmt.Errorf("validForTracks must be positive")
	}

	ranges := map[string]*Range{
		"bpm":                s.Filters.BPM,
		"danceability":       s.Filters.Danceability,
		"integratedLoudness": s.Filters.IntegratedLoudness,
		"loudnessRange":      s.Filters.LoudnessRange,
		"dynamicComplexity":  s.Filters.DynamicComplexity,
		"brightness":         s.Filters.Brightness,
		"bassRatio":          s.Filters.BassRatio,
		"onsetRate":          s.Filters.OnsetRate,
	}

	for name, value := range ranges {
		if value == nil {
			continue
		}

		if math.IsNaN(value.Min) || math.IsInf(value.Min, 0) ||
			math.IsNaN(value.Max) || math.IsInf(value.Max, 0) {
			return fmt.Errorf("%s range must contain finite values", name)
		}

		if value.Min > value.Max {
			return fmt.Errorf("%s minimum exceeds maximum", name)
		}
	}

	return nil
}
