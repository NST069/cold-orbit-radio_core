package config

import (
	"fmt"
	"os"
	"strconv"
	"strings"
	"time"

	"gopkg.in/yaml.v3"
)

type Config struct {
	App      AppConfig      `yaml:"app"`
	Redis    RedisConfig    `yaml:"redis"`
	Postgres PostgresConfig `yaml:"postgres"`
	LLM      LLMConfig      `yaml:"llm"`
}

type AppConfig struct {
	Name            string `yaml:"name"`
	Environment     string `yaml:"environment"`
	ShutdownTimeout string `yaml:"shutdown_timeout"`
}

type RedisConfig struct {
	Address  string `yaml:"address"`
	Username string `yaml:"username"`
	Password string `yaml:"password"`
	Database int    `yaml:"database"`
}

type PostgresConfig struct {
	Host           string `yaml:"host"`
	Port           int    `yaml:"port"`
	Database       string `yaml:"database"`
	Username       string `yaml:"username"`
	Password       string `yaml:"password"`
	Schema         string `yaml:"schema"`
	MaxConnections int    `yaml:"max_connections"`
}

type LLMConfig struct {
	Enabled  bool   `yaml:"enabled"`
	Cooldown string `yaml:"cooldown"`

	Provider string `yaml:"provider"`
	BaseURL  string `yaml:"base_url"`
	APIKey   string `yaml:"api_key"`
	Model    string `yaml:"model"`
	Timeout  string `yaml:"timeout"`
}

func Load(path string) (*Config, error) {
	data, err := os.ReadFile(path)
	if err != nil {
		return nil, fmt.Errorf("read config: %w", err)
	}

	expanded := os.ExpandEnv(string(data))

	var cfg Config
	if err := yaml.Unmarshal([]byte(expanded), &cfg); err != nil {
		return nil, fmt.Errorf("parse config: %w", err)
	}

	if value, exists := os.LookupEnv("LLM_ENABLED"); exists {
		enabled, err := strconv.ParseBool(value)
		if err != nil {
			return nil, fmt.Errorf("invalid LLM_ENABLED: %w", err)
		}

		cfg.LLM.Enabled = enabled
	}

	if value, exists := os.LookupEnv("LLM_COOLDOWN"); exists {
		cfg.LLM.Cooldown = value
	}

	if strings.TrimSpace(cfg.LLM.Cooldown) == "" {
		cfg.LLM.Cooldown = "30m"
	}

	if err := cfg.Validate(); err != nil {
		return nil, err
	}

	return &cfg, nil
}

func (c *Config) Validate() error {
	var missing []string

	required := map[string]string{
		"app.name":             c.App.Name,
		"app.environment":      c.App.Environment,
		"app.shutdown_timeout": c.App.ShutdownTimeout,
		"redis.address":        c.Redis.Address,
		"postgres.host":        c.Postgres.Host,
		"postgres.database":    c.Postgres.Database,
		"postgres.username":    c.Postgres.Username,
		"postgres.schema":      c.Postgres.Schema,
	}

	for name, value := range required {
		if strings.TrimSpace(value) == "" {
			missing = append(missing, name)
		}
	}

	if len(missing) > 0 {
		return fmt.Errorf(
			"missing required config: %s",
			strings.Join(missing, ", "),
		)
	}

	if c.Postgres.Port <= 0 || c.Postgres.Port > 65535 {
		return fmt.Errorf("postgres.port must be between 1 and 65535")
	}

	if c.Postgres.MaxConnections <= 0 {
		return fmt.Errorf("postgres.max_connections must be positive")
	}

	if c.Redis.Database < 0 {
		return fmt.Errorf("redis.database must not be negative")
	}

	if _, err := time.ParseDuration(c.LLM.Timeout); err != nil {
		return fmt.Errorf("invalid llm.timeout: %w", err)
	}

	if _, err := time.ParseDuration(c.App.ShutdownTimeout); err != nil {
		return fmt.Errorf("invalid app.shutdown_timeout: %w", err)
	}

	if _, err := time.ParseDuration(c.LLM.Cooldown); err != nil {
		return fmt.Errorf("invalid llm.cooldown: %w", err)
	}

	if c.LLM.Enabled {
		llmRequired := map[string]string{
			"llm.provider": c.LLM.Provider,
			"llm.base_url": c.LLM.BaseURL,
			"llm.api_key":  c.LLM.APIKey,
			"llm.model":    c.LLM.Model,
			"llm.timeout":  c.LLM.Timeout,
		}

		for name, value := range llmRequired {
			if strings.TrimSpace(value) == "" {
				missing = append(missing, name)
			}
		}

		if _, err := time.ParseDuration(c.LLM.Timeout); err != nil {
			return fmt.Errorf("invalid llm.timeout: %w", err)
		}
	}

	return nil
}
