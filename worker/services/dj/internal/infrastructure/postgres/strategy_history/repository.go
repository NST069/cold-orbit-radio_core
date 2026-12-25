package strategy_history

import (
	"context"
	"fmt"
	"regexp"

	app "cor-dj/internal/application/strategy"

	"github.com/jackc/pgx/v5"
	"github.com/jackc/pgx/v5/pgxpool"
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
		table: fmt.Sprintf(`"%s".strategy_history`, schema),
	}, nil
}

func (r *Repository) SaveStarted(
	ctx context.Context,
	entry app.StrategyHistoryEntry,
) (bool, error) {
	query := fmt.Sprintf(`
		INSERT INTO %s (
			event_id,
			strategy_id,
			strategy_name,
			description,
			started_at,
			track_id,
			artist,
			title,
			album
		)
		VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9)
		ON CONFLICT (event_id) DO NOTHING
	`, r.table)

	result, err := r.pool.Exec(
		ctx,
		query,
		entry.EventID,
		entry.Strategy.ID,
		entry.Strategy.Name,
		entry.Strategy.Description,
		entry.StartedAt,
		entry.TrackID,
		entry.Artist,
		entry.Title,
		entry.Album,
	)
	if err != nil {
		return false, fmt.Errorf("save started strategy: %w", err)
	}

	return result.RowsAffected() > 0, nil
}

func (r *Repository) FindLatest(
	ctx context.Context,
) (*app.StrategyHistoryEntry, error) {
	query := fmt.Sprintf(`
		SELECT
			event_id,
			strategy_id,
			strategy_name,
			description,
			started_at,
			track_id,
			artist,
			title,
			album
		FROM %s
		ORDER BY started_at DESC, created_at DESC, event_id DESC
		LIMIT 1
	`, r.table)

	return r.find(ctx, query)
}

func (r *Repository) FindLatestExcept(
	ctx context.Context,
	eventID string,
) (*app.StrategyHistoryEntry, error) {
	query := fmt.Sprintf(`
		SELECT
			event_id,
			strategy_id,
			strategy_name,
			description,
			started_at,
			track_id,
			artist,
			title,
			album
		FROM %s
		WHERE event_id <> $1
		ORDER BY started_at DESC, created_at DESC, event_id DESC
		LIMIT 1
	`, r.table)

	return r.find(ctx, query, eventID)
}

func (r *Repository) find(
	ctx context.Context,
	query string,
	args ...interface{},
) (*app.StrategyHistoryEntry, error) {
	var entry app.StrategyHistoryEntry

	err := r.pool.QueryRow(ctx, query, args...).Scan(
		&entry.EventID,
		&entry.Strategy.ID,
		&entry.Strategy.Name,
		&entry.Strategy.Description,
		&entry.StartedAt,
		&entry.TrackID,
		&entry.Artist,
		&entry.Title,
		&entry.Album,
	)

	if err != nil {
		if err == pgx.ErrNoRows {
			return nil, nil
		}

		return nil, fmt.Errorf("find strategy history: %w", err)
	}

	return &entry, nil
}

var _ app.StrategyHistoryRepository = (*Repository)(nil)
