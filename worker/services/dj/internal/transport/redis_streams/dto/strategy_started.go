package dto

import "time"

type StrategyStartedEvent struct {
	EventID    string        `json:"eventId"`
	StrategyID string        `json:"strategyId"`
	StartedAt  time.Time     `json:"startedAt"`
	Track      TrackSnapshot `json:"track"`
}

type TrackSnapshot struct {
	TrackID string `json:"trackId"`
	Artist  string `json:"artist"`
	Title   string `json:"title"`
	Album   string `json:"album"`
}
