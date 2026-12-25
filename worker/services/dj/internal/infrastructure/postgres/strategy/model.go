package strategy

import "time"

type strategyRequestRow struct {
	RequestID string
	Status    string
	Strategy  []byte
	CreatedAt time.Time
	UpdatedAt time.Time
}
