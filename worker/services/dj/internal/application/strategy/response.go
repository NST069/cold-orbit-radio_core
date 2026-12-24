package strategy

import domain "cor-dj/internal/domain/strategy"

type strategyResponse struct {
	Name           string         `json:"name"`
	Description    string         `json:"description"`
	ValidForTracks int            `json:"validForTracks"`
	Filters        domain.Filters `json:"filters"`
}
