package llm

import (
	"fmt"
)

type ProviderError struct {
	StatusCode int
	Type       string
	Code       string
	Message    string
}

func (e *ProviderError) Error() string {
	return fmt.Sprintf(
		"LLM Provider returned HTTP %d: %s",
		e.StatusCode,
		e.Message,
	)
}

func (e *ProviderError) IsRateLimit() bool {
	return e.StatusCode == 429
}
