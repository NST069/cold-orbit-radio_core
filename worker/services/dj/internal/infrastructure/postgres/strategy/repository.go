package strategy

import (
	"context"
	"encoding/json"
	"fmt"
	"regexp"

	"github.com/jackc/pgx/v5"
	"github.com/jackc/pgx/v5/pgxpool"

	app "cor-dj/internal/application/strategy"
	domain "cor-dj/internal/domain/strategy"
)

var schemaPattern = regexp.MustCompile(`^[a-zA-Z_][a-zA-Z0-9_]*$`)

type Repository struct {
	pool  *pgxpool.Pool
	table string
}

func NewRepository(
	pool *pgxpool.Pool,
	schema string,
) (*Repository, error) {
	if !schemaPattern.MatchString(schema) {
		return nil, fmt.Errorf("invalid PostgreSQL schema name: %s", schema)
	}

	return &Repository{
		pool:  pool,
		table: fmt.Sprintf(`"%s".strategy_requests`, schema),
	}, nil
}

func (r *Repository) FindByRequestID(
	ctx context.Context,
	requestID string,
) (*domain.StrategyRequestRecord, error) {
	query := fmt.Sprintf(`
        SELECT request_id, status, strategy, created_at, updated_at
        FROM %s
        WHERE request_id = $1
    `, r.table)

	var record domain.StrategyRequestRecord
	var strategyJSON []byte

	err := r.pool.QueryRow(ctx, query, requestID).Scan(
		&record.RequestID,
		&record.Status,
		&strategyJSON,
		&record.CreatedAt,
		&record.UpdatedAt,
	)

	if err != nil {
		if err == pgx.ErrNoRows {
			return nil, nil
		}

		return nil, fmt.Errorf("find strategy request: %w", err)
	}

	if len(strategyJSON) > 0 {
		var value domain.Strategy

		if err := json.Unmarshal(strategyJSON, &value); err != nil {
			return nil, fmt.Errorf("decode stored strategy: %w", err)
		}

		record.Strategy = &value
	}

	return &record, nil
}

func (r *Repository) SaveCompleted(
	ctx context.Context,
	requestID string,
	strategy domain.Strategy,
) error {
	strategyJSON, err := json.Marshal(strategy)
	if err != nil {
		return fmt.Errorf("marshal strategy: %w", err)
	}

	query := fmt.Sprintf(`
        INSERT INTO %s (
            request_id,
            status,
            strategy
        )
        VALUES ($1, $2, $3)
        ON CONFLICT (request_id) DO NOTHING
    `, r.table)

	_, err = r.pool.Exec(
		ctx,
		query,
		requestID,
		domain.RequestStatusCompleted,
		strategyJSON,
	)
	if err != nil {
		return fmt.Errorf("save completed strategy request: %w", err)
	}

	return nil
}

func (r *Repository) FindByStrategyID(
	ctx context.Context,
	strategyID string,
) (*domain.Strategy, error) {
	query := fmt.Sprintf(`
		SELECT strategy
		FROM %s
		WHERE strategy->>'strategyId' = $1
		  AND status = $2
		LIMIT 1
	`, r.table)

	var strategyJSON []byte

	err := r.pool.QueryRow(
		ctx,
		query,
		strategyID,
		domain.RequestStatusCompleted,
	).Scan(&strategyJSON)

	if err != nil {
		if err == pgx.ErrNoRows {
			return nil, nil
		}

		return nil, fmt.Errorf("find strategy by ID: %w", err)
	}

	var strategy domain.Strategy
	if err := json.Unmarshal(strategyJSON, &strategy); err != nil {
		return nil, fmt.Errorf("decode stored strategy: %w", err)
	}

	return &strategy, nil
}

var _ app.StrategyRequestRepository = (*Repository)(nil)
