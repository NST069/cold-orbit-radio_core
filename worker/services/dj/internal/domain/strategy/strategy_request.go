package strategy

import "time"

type StrategyRequestRecord struct {
	RequestID string
	Status    string
	Strategy  *Strategy
	CreatedAt time.Time
	UpdatedAt time.Time
}

const (
	RequestStatusProcessing = "PROCESSING"
	RequestStatusCompleted  = "COMPLETED"
)
