package llm

import (
	"bytes"
	"context"
	"encoding/json"
	"fmt"
	"io"
	"net/http"
	"net/url"
	"strings"
	"time"

	"cor-dj/internal/config"

	domainllm "cor-dj/internal/domain/llm"
)

const maxResponseSize = 2 * 1024 * 1024

type Client struct {
	httpClient *http.Client
	baseURL    string
	apiKey     string
	model      string
}

func NewClient(cfg config.LLMConfig) (*Client, error) {
	baseURL := strings.TrimRight(cfg.BaseURL, "/")

	parsedURL, err := url.Parse(baseURL)
	if err != nil {
		return nil, fmt.Errorf("parse LLM base URL: %w", err)
	}

	if parsedURL.Scheme == "" || parsedURL.Host == "" {
		return nil, fmt.Errorf("invalid LLM base URL")
	}

	if strings.TrimSpace(cfg.APIKey) == "" {
		return nil, fmt.Errorf("LLM API key is required")
	}

	if strings.TrimSpace(cfg.Model) == "" {
		return nil, fmt.Errorf("LLM model is required")
	}

	timeout, err := time.ParseDuration(cfg.Timeout)
	if err != nil {
		return nil, fmt.Errorf("parse LLM timeout: %w", err)
	}

	return &Client{
		httpClient: &http.Client{
			Timeout: timeout,
		},
		baseURL: baseURL,
		apiKey:  cfg.APIKey,
		model:   cfg.Model,
	}, nil
}

func (c *Client) Complete(
	ctx context.Context,
	messages []chatMessage,
	temperature float64,
	maxTokens int,
) (string, error) {
	requestBody := chatCompletionRequest{
		Model:       c.model,
		Messages:    messages,
		Temperature: temperature,
		MaxTokens:   maxTokens,
		ResponseFormat: responseFormat{
			Type: "json_object",
		},
	}

	body, err := json.Marshal(requestBody)
	if err != nil {
		return "", fmt.Errorf("marshal LLM request: %w", err)
	}

	request, err := http.NewRequestWithContext(
		ctx,
		http.MethodPost,
		c.baseURL+"/chat/completions",
		bytes.NewReader(body),
	)
	if err != nil {
		return "", fmt.Errorf("create LLM request: %w", err)
	}

	request.Header.Set("Authorization", "Bearer "+c.apiKey)
	request.Header.Set("Content-Type", "application/json")
	request.Header.Set("X-Title", "Cold Orbit Radio")

	response, err := c.httpClient.Do(request)
	if err != nil {
		return "", fmt.Errorf("send LLM request: %w", err)
	}
	defer response.Body.Close()

	responseBody, err := io.ReadAll(
		io.LimitReader(response.Body, maxResponseSize),
	)
	if err != nil {
		return "", fmt.Errorf("read LLM response: %w", err)
	}

	if response.StatusCode < 200 || response.StatusCode >= 300 {
		return "", decodeProviderError(
			response.StatusCode,
			responseBody,
		)
	}

	var result chatCompletionResponse
	if err := json.Unmarshal(responseBody, &result); err != nil {
		return "", fmt.Errorf("decode LLM response: %w", err)
	}

	if result.Error != nil {
		return "", &domainllm.ProviderError{
			StatusCode: response.StatusCode,
			Type:       result.Error.Type,
			Code:       decodeErrorCode(result.Error.Code),
			Message:    result.Error.Message,
		}
	}

	if len(result.Choices) == 0 {
		return "", fmt.Errorf("LLM returned no choices")
	}

	content := strings.TrimSpace(result.Choices[0].Message.Content)
	if content == "" {
		return "", fmt.Errorf("LLM returned empty content")
	}

	return content, nil
}

func decodeProviderError(
	statusCode int,
	body []byte,
) error {
	var response struct {
		Error openRouterError `json:"error"`
	}

	_ = json.Unmarshal(body, &response)

	code := decodeErrorCode(response.Error.Code)

	if code == "" && statusCode == http.StatusTooManyRequests {
		code = "rate_limit_exceeded"
	}

	return &domainllm.ProviderError{
		StatusCode: statusCode,
		Type:       response.Error.Type,
		Code:       code,
		Message:    response.Error.Message,
	}
}

func decodeErrorCode(raw json.RawMessage) string {
	if len(raw) == 0 {
		return ""
	}

	var stringValue string
	if err := json.Unmarshal(raw, &stringValue); err == nil {
		return stringValue
	}

	return strings.TrimSpace(string(raw))
}
