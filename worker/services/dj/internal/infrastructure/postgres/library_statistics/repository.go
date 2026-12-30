package library_statistics

import (
	"context"
	"fmt"
	"regexp"
	"time"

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
		table: fmt.Sprintf(`"%s".library_feature_statistics`, schema),
	}, nil
}

func (r *Repository) Find(
	ctx context.Context,
) (*domain.LibraryStatistics, error) {
	query := fmt.Sprintf(`
		SELECT
			feature_name,
			track_count,
			min_value,
			p05,
			p10,
			q1,
			median,
			q3,
			p90,
			p95,
			max_value,
			calculated_at
		FROM %s
	`, r.table)

	rows, err := r.pool.Query(ctx, query)
	if err != nil {
		return nil, fmt.Errorf("query library statistics: %w", err)
	}
	defer rows.Close()

	result := &domain.LibraryStatistics{
		Features: make(map[string]domain.FeatureStatistics),
	}

	var calculatedAt time.Time
	first := true

	for rows.Next() {
		var name string
		var feature domain.FeatureStatistics
		var rowCalculatedAt time.Time

		if err := rows.Scan(
			&name,
			&feature.TrackCount,
			&feature.Min,
			&feature.P05,
			&feature.P10,
			&feature.Q1,
			&feature.Median,
			&feature.Q3,
			&feature.P90,
			&feature.P95,
			&feature.Max,
			&rowCalculatedAt,
		); err != nil {
			return nil, fmt.Errorf("scan library statistics: %w", err)
		}

		if first {
			calculatedAt = rowCalculatedAt
			first = false
		} else if !calculatedAt.Equal(rowCalculatedAt) {
			return nil, fmt.Errorf("inconsistent library statistics calculation timestamps")
		}

		result.Features[name] = feature
	}

	if err := rows.Err(); err != nil {
		return nil, fmt.Errorf("iterate library statistics: %w", err)
	}

	if first {
		return nil, nil
	}

	result.CalculatedAt = calculatedAt

	return result, nil
}

var _ app.LibraryStatisticsRepository = (*Repository)(nil)
