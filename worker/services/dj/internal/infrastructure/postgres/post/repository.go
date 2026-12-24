package post

import (
	"context"
	"fmt"
	"regexp"

	app "cor-dj/internal/application/post"
	domain "cor-dj/internal/domain/post"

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
		table: fmt.Sprintf(`"%s".posts`, schema),
	}, nil
}

func (r *Repository) FindByEventID(
	ctx context.Context,
	eventID string,
) (*app.PostRecord, error) {
	query := fmt.Sprintf(`
		SELECT event_id, strategy_id, post_id, type, content, status
		FROM %s
		WHERE event_id = $1
	`, r.table)

	return r.scanRecord(ctx, query, eventID)
}

func (r *Repository) SaveGenerated(
	ctx context.Context,
	eventID string,
	strategyID string,
	post domain.Post,
) (*app.PostRecord, error) {
	query := fmt.Sprintf(`
		INSERT INTO %s (
			post_id,
			event_id,
			strategy_id,
			type,
			content,
			status
		)
		VALUES ($1, $2, $3, $4, $5, $6)
		ON CONFLICT (event_id) DO NOTHING
	`, r.table)

	_, err := r.pool.Exec(
		ctx,
		query,
		post.ID,
		eventID,
		strategyID,
		post.Type,
		post.Content,
		app.PostStatusGenerated,
	)
	if err != nil {
		return nil, fmt.Errorf("save generated post: %w", err)
	}

	record, err := r.FindByEventID(ctx, eventID)
	if err != nil {
		return nil, fmt.Errorf("load saved post: %w", err)
	}

	if record == nil {
		return nil, fmt.Errorf("saved post not found for event %s", eventID)
	}

	if record.StrategyID != strategyID {
		return nil, fmt.Errorf(
			"post strategy mismatch for event %s",
			eventID,
		)
	}

	return record, nil
}

func (r *Repository) MarkPublished(
	ctx context.Context,
	eventID string,
) error {
	query := fmt.Sprintf(`
		UPDATE %s
		SET status = $1,
		    published_at = COALESCE(published_at, NOW())
		WHERE event_id = $2
			AND status = $3
	`, r.table)

	result, err := r.pool.Exec(
		ctx,
		query,
		app.PostStatusPublished,
		eventID,
		app.PostStatusGenerated,
	)
	if err != nil {
		return fmt.Errorf("mark post as published: %w", err)
	}

	if result.RowsAffected() == 0 {
		return fmt.Errorf("post not found for event %s", eventID)
	}

	return nil
}

func (r *Repository) scanRecord(
	ctx context.Context,
	query string,
	args ...interface{},
) (*app.PostRecord, error) {
	var record app.PostRecord

	err := r.pool.QueryRow(ctx, query, args...).Scan(
		&record.EventID,
		&record.StrategyID,
		&record.Post.ID,
		&record.Post.Type,
		&record.Post.Content,
		&record.Status,
	)

	if err != nil {
		if err == pgx.ErrNoRows {
			return nil, nil
		}

		return nil, fmt.Errorf("find post: %w", err)
	}

	return &record, nil
}

var _ app.PostRepository = (*Repository)(nil)
