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

	llmapp "cor-dj/internal/application/llm"
	postapp "cor-dj/internal/application/post"
	strategyapp "cor-dj/internal/application/strategy"
	"cor-dj/internal/config"
	domainllm "cor-dj/internal/domain/llm"
	"cor-dj/internal/infrastructure/llm"
	"cor-dj/internal/infrastructure/postgres"
	postgreslibrarystatistics "cor-dj/internal/infrastructure/postgres/library_statistics"
	postgrespost "cor-dj/internal/infrastructure/postgres/post"
	postgresstrategy "cor-dj/internal/infrastructure/postgres/strategy"
	postgresstrategyhistory "cor-dj/internal/infrastructure/postgres/strategy_history"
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

	llmAvailabilityStore := redisclient.NewLLMAvailabilityStore(redis)

	llmCooldown, err := time.ParseDuration(cfg.LLM.Cooldown)
	if err != nil {
		cancel()
		return fmt.Errorf("parse LLM cooldown: %w", err)
	}

	llmGate := llmapp.NewGate(
		cfg.LLM.Enabled,
		llmCooldown,
		llmAvailabilityStore,
	)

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

	//LLM
	var llmClient *llm.Client

	if cfg.LLM.Enabled {
		llmClient, err = llm.NewClient(cfg.LLM)
		if err != nil {
			cancel()
			return fmt.Errorf("create LLM client: %w", err)
		}
	} else {
		logger.Warn("LLM generation disabled by configuration")
	}

	//Strategy
	//strategyGenerator := llm.NewFakeStrategyGenerator()
	libraryStatisticsRepository, err := postgreslibrarystatistics.NewRepository(
		pgPool,
		"public",
	)
	if err != nil {
		cancel()
		return fmt.Errorf("create library statistics repository: %w", err)
	}
	strategyGenerator := llm.NewStrategyGenerator(
		llmClient,
		libraryStatisticsRepository,
		logger,
	)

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

	strategyHistoryRepository, err := postgresstrategyhistory.NewRepository(
		pgPool,
		cfg.Postgres.Schema,
	)
	if err != nil {
		cancel()
		return fmt.Errorf("create strategy history repository: %w", err)
	}

	strategyService := strategyapp.NewService(
		strategyGenerator,
		strategyPublisher,
		strategyPublisher,
		strategyRepository,
		llmGate,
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
	//postGenerator := llm.NewFakePostGenerator()
	postGenerator := llm.NewPostGenerator(llmClient)

	postPublisher := redisclient.NewPostPublisher(
		redis,
		redisstreams.StreamNotifications,
		redisstreams.StreamRotation,
	)

	postRepository, err := postgrespost.NewRepository(
		pgPool,
		cfg.Postgres.Schema,
	)
	if err != nil {
		cancel()
		return fmt.Errorf("create post repository: %w", err)
	}

	postService := postapp.NewService(
		postGenerator,
		postPublisher,
		postPublisher,
		postRepository,
		llmGate,
		logger,
	)

	if err := router.Register(
		"DJ_STRATEGY_STARTED",
		func(
			ctx context.Context,
			event redisstreams.StreamEvent,
		) error {
			var payload redisstreams.StrategyStartedEvent

			if err := json.Unmarshal([]byte(event.Payload), &payload); err != nil {
				return fmt.Errorf("decode strategy started event: %w", err)
			}

			if err := payload.Validate(event.EventID); err != nil {
				return fmt.Errorf("validate strategy started event: %w", err)
			}

			strategy, err := strategyRepository.FindByStrategyID(ctx, payload.StrategyID)
			if err != nil {
				return fmt.Errorf("find started strategy: %w", err)
			}
			if strategy == nil {
				failure := domainllm.Failure{
					Type:    "DEPENDENCY_NOT_FOUND",
					Code:    "strategy_not_found",
					Message: fmt.Sprintf("strategy not found: %s", payload.StrategyID),
				}

				if err := postService.Reject(ctx, payload.RequestID, failure); err != nil {
					return fmt.Errorf("publish strategy lookup failure: %w", err)
				}

				return nil
			}

			previous, err := strategyHistoryRepository.FindLatestExcept(ctx, event.EventID)
			if err != nil {
				return fmt.Errorf("find previous strategy: %w", err)
			}

			historyEntry := strategyapp.StrategyHistoryEntry{
				EventID:   event.EventID,
				Strategy:  *strategy,
				StartedAt: payload.StartedAt,
				TrackID:   payload.Track.TrackID,
				Artist:    payload.Track.Artist,
				Title:     payload.Track.Title,
				Album:     payload.Track.Album,
			}

			_, err = strategyHistoryRepository.SaveStarted(ctx, historyEntry)
			if err != nil {
				return fmt.Errorf("save strategy history: %w", err)
			}

			request := postapp.PostRequest{
				EventID:      event.EventID,
				RequestID:    payload.RequestID,
				StrategyID:   strategy.ID,
				StrategyName: strategy.Name,
				Description:  strategy.Description,
				TrackArtist:  payload.Track.Artist,
				TrackTitle:   payload.Track.Title,
				TrackAlbum:   payload.Track.Album,
			}

			if previous != nil {
				request.PreviousStrategyID = previous.Strategy.ID
				request.PreviousStrategyName = previous.Strategy.Name
				request.PreviousStrategyDescription = previous.Strategy.Description
			}

			logger.Info(
				"strategy started event received",
				"event_id", event.EventID,
				"request_id", payload.RequestID,
				"strategy_id", strategy.ID,
				"previous_strategy_id", request.PreviousStrategyID,
				"track_id", payload.Track.TrackID,
			)

			if err := postService.HandleStrategyStarted(ctx, request); err != nil {
				return fmt.Errorf("handle strategy started event: %w", err)
			}

			return nil
		},
	); err != nil {
		cancel()
		return fmt.Errorf("register strategy started handler: %w", err)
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
