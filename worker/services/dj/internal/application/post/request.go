package post

type PostRequest struct {
	RequestID    string `json:"-"`
	StrategyID   string `json:"strategyId"`
	StrategyName string `json:"strategyName"`
	Description  string `json:"description"`
}
