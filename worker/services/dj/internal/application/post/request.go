package post

type PostRequest struct {
	EventID   string `json:"-"`
	RequestID string `json:"-"`

	PreviousStrategyID          string `json:"previousStrategyId,omitempty"`
	PreviousStrategyName        string `json:"previousStrategyName,omitempty"`
	PreviousStrategyDescription string `json:"previousStrategyDescription,omitempty"`

	StrategyID   string `json:"strategyId"`
	StrategyName string `json:"strategyName"`
	Description  string `json:"description"`

	TrackArtist string `json:"trackArtist,omitempty"`
	TrackTitle  string `json:"trackTitle,omitempty"`
	TrackAlbum  string `json:"trackAlbum,omitempty"`
}
