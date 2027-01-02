package redisstreams

import (
	"fmt"
	"strings"
	"time"

	"github.com/google/uuid"
)

type StrategyStartedEvent struct {
	RequestID  string    `json:"requestId"`
	StrategyID string    `json:"strategyId"`
	StartedAt  time.Time `json:"startedAt"`
	Track      TrackInfo `json:"track"`
}

type TrackInfo struct {
	TrackID string `json:"trackId"`
	Artist  string `json:"artist"`
	Title   string `json:"title"`
	Album   string `json:"album"`
}

func (e StrategyStartedEvent) Validate(envelopeEventID string) error {

	if _, err := uuid.Parse(e.RequestID); err != nil {
		return fmt.Errorf("invalid requestId: %w", err)
	}

	if _, err := uuid.Parse(e.StrategyID); err != nil {
		return fmt.Errorf("invalid strategyId: %w", err)
	}

	if e.StartedAt.IsZero() {
		return fmt.Errorf("startedAt is required")
	}

	if _, err := uuid.Parse(e.Track.TrackID); err != nil {
		return fmt.Errorf("invalid trackId: %w", err)
	}

	if strings.TrimSpace(e.Track.Artist) == "" {
		return fmt.Errorf("track artist is required")
	}

	if strings.TrimSpace(e.Track.Title) == "" {
		return fmt.Errorf("track title is required")
	}

	return nil
}
