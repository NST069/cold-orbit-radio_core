package main

import (
	"context"
	"encoding/json"
	"errors"
	"fmt"
	"log/slog"
	"os"
	"os/signal"
	"syscall"
	"time"

	postapp "cor-dj/internal/application/post"
	strategyapp "cor-dj/internal/application/strategy"
	"cor-dj/internal/config"
	"cor-dj/internal/infrastructure/llm"
	"cor-dj/internal/infrastructure/postgres"
	postgresstrategy "cor-dj/internal/infrastructure/postgres/strategy"
	redisclient "cor-dj/internal/infrastructure/redis"
	redisstreams "cor-dj/internal/transport/redis_streams"
)

func main() {
	logger := slog.New(slog.NewJSONHandler(os.Stdout, nil))

	if err := run(logger); err != nil {
		logger.Error("application failed", "error", err)
		os.Exit(1)
	}
}

func run(logger *slog.Logger) error {
	ctx, stop := signal.NotifyContext(
		context.Background(),
		syscall.SIGINT,
		syscall.SIGTERM,
	)
	defer stop()

	cfg, err := config.Load("configs/config.yml")
	if err != nil {
		return fmt.Errorf("load config: %w", err)
	}

	logger.Info(
		"starting application",
		"name", cfg.App.Name,
		"environment", cfg.App.Environment,
	)

	startupCtx, cancel := context.WithTimeout(ctx, 15*time.Second)

	// Postgres
	pgPool, err := postgres.NewPool(startupCtx, cfg.Postgres)
	if err != nil {
		cancel()
		return fmt.Errorf("initialize postgres: %w", err)
	}
	defer pgPool.Close()

	if err := postgres.RunMigrations(
		startupCtx,
		pgPool,
		cfg.Postgres.Schema,
	); err != nil {
		cancel()
		return fmt.Errorf("run migrations: %w", err)
	}

	// Redis
	redis, err := redisclient.NewClient(startupCtx, cfg.Redis)
	if err != nil {
		cancel()
		return fmt.Errorf("initialize redis: %w", err)
	}
	defer redis.Close()

	redisStreams := redisstreams.NewClient(redis)

	if err := redisStreams.EnsureConsumerGroup(
		startupCtx,
		redisstreams.StreamDJIncoming,
		redisstreams.GroupDJIncoming,
	); err != nil {
		cancel()
		return fmt.Errorf("initialize redis consumer group: %w", err)
	}

	logger.Info(
		"redis consumer group initialized",
		"stream", redisstreams.StreamDJIncoming,
		"group", redisstreams.GroupDJIncoming,
	)

	router := redisstreams.NewRouter()

	//Strategy
	strategyGenerator := llm.NewFakeStrategyGenerator()

	strategyPublisher := redisclient.NewStrategyPublisher(
		redis,
		redisstreams.StreamRotation,
	)

	strategyRepository, err := postgresstrategy.NewRepository(
		pgPool,
		cfg.Postgres.Schema,
	)
	if err != nil {
		cancel()
		return fmt.Errorf("create strategy repository: %w", err)
	}

	strategyService := strategyapp.NewService(
		strategyGenerator,
		strategyPublisher,
		strategyRepository,
		logger,
	)

	if err := router.Register(
		"DJ_STRATEGY_REQUESTED",
		func(ctx context.Context, event redisstreams.StreamEvent) error {
			var request strategyapp.StrategyRequest
			if err := json.Unmarshal([]byte(event.Payload), &request); err != nil {
				return fmt.Errorf(
					"%w: decode strategy request payload: %v",
					redisstreams.ErrInvalidEvent,
					err,
				)
			}

			logger.Info(
				"strategy request received",
				"event_id", event.EventID,
				"payload", event.Payload,
			)

			if err := strategyService.HandleRequest(ctx, request); err != nil {
				if errors.Is(err, strategyapp.ErrInvalidRequest) {
					return fmt.Errorf(
						"%w: %v",
						redisstreams.ErrInvalidEvent,
						err,
					)
				}

				return err
			}

			return nil
		},
	); err != nil {
		cancel()
		return fmt.Errorf("register strategy handler: %w", err)
	}
	//

	//Post
	postGenerator := llm.NewFakePostGenerator()

	postPublisher := redisclient.NewPostPublisher(
		redis,
		redisstreams.StreamNotifications,
	)

	postService := postapp.NewService(
		postGenerator,
		postPublisher,
		logger,
	)

	if err := router.Register(
		"MOOD_CHANGED",
		func(ctx context.Context, event redisstreams.StreamEvent) error {
			var request postapp.PostRequest

			if err := json.Unmarshal(
				[]byte(event.Payload),
				&request,
			); err != nil {
				return fmt.Errorf(
					"%w: decode mood changed payload: %v",
					redisstreams.ErrInvalidEvent,
					err,
				)
			}

			request.RequestID = event.EventID

			logger.Info(
				"mood changed event received",
				"event_id", event.EventID,
				"strategy_id", request.StrategyID,
			)

			if err := postService.HandleMoodChanged(ctx, request); err != nil {
				if errors.Is(err, postapp.ErrInvalidRequest) {
					return fmt.Errorf(
						"%w: %v",
						redisstreams.ErrInvalidEvent,
						err,
					)
				}

				return err
			}

			return nil
		},
	); err != nil {
		cancel()
		return fmt.Errorf("register mood changed handler: %w", err)
	}
	//

	consumer := redisstreams.NewConsumer(
		redisStreams,
		redisstreams.StreamDJIncoming,
		redisstreams.GroupDJIncoming,
		cfg.App.Name,
		logger,
	)

	go func() {
		if err := consumer.Run(ctx, router.Handle); err != nil {
			logger.Error("redis consumer stopped", "error", err)
		}
	}()

	cancel()

	logger.Info("infrastructure initialized")

	<-ctx.Done()

	logger.Info("shutdown signal received")

	return nil
}
