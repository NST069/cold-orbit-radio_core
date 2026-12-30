package strategy

import "time"

type LibraryStatistics struct {
	CalculatedAt time.Time                    `json:"calculatedAt"`
	Features     map[string]FeatureStatistics `json:"features"`
}

type FeatureStatistics struct {
	TrackCount int     `json:"trackCount"`
	Min        float64 `json:"min"`
	P05        float64 `json:"p05"`
	P10        float64 `json:"p10"`
	Q1         float64 `json:"q1"`
	Median     float64 `json:"median"`
	Q3         float64 `json:"q3"`
	P90        float64 `json:"p90"`
	P95        float64 `json:"p95"`
	Max        float64 `json:"max"`
}
