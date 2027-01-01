package llm

import "time"

const (
	FailureTypeDisabled   = "GENERATION_DISABLED"
	FailureTypeRateLimit  = "RATE_LIMIT"
	FailureTypeProvider   = "PROVIDER_ERROR"
	FailureTypeGeneration = "GENERATION_ERROR"

	FailureCodeDisabled   = "llm_disabled"
	FailureCodeManual     = "llm_manually_disabled"
	FailureCodeRateLimit  = "rate_limit_exceeded"
	FailureCodeProvider   = "llm_provider_error"
	FailureCodeGeneration = "generation_failed"
)

type Failure struct {
	Type    string `json:"type"`
	Code    string `json:"code"`
	Message string `json:"message"`
}

type FailureResponse struct {
	RequestID string     `json:"requestId"`
	Error     Failure    `json:"error"`
	RetryAt   *time.Time `json:"retryAt"`
}
