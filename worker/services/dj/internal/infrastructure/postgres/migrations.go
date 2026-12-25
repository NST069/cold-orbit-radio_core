package postgres

import (
	"context"
	"embed"
	"fmt"
	"io/fs"
	"path/filepath"
	"regexp"
	"sort"
	"strconv"
	"strings"

	"github.com/jackc/pgx/v5/pgxpool"
)

//go:embed migrations/*.sql
var migrationFiles embed.FS

var migrationPattern = regexp.MustCompile(`^(\d+)_(.+)\.sql$`)

type Migration struct {
	Version int64
	Name    string
	Content string
}

func RunMigrations(ctx context.Context, pool *pgxpool.Pool, schema string) error {
	if err := createMigrationTable(ctx, pool, schema); err != nil {
		return err
	}

	migrations, err := loadMigrations()
	if err != nil {
		return fmt.Errorf("load migrations: %w", err)
	}

	for _, migration := range migrations {
		applied, err := isMigrationApplied(ctx, pool, schema, migration.Version)
		if err != nil {
			return err
		}

		if applied {
			continue
		}

		if err := applyMigration(ctx, pool, schema, migration); err != nil {
			return err
		}
	}

	return nil
}

func createMigrationTable(ctx context.Context, pool *pgxpool.Pool, schema string) error {
	if !regexp.MustCompile(`^[a-zA-Z_][a-zA-Z0-9_]*$`).MatchString(schema) {
		return fmt.Errorf("invalid schema name: %s", schema)
	}

	_, err := pool.Exec(ctx, fmt.Sprintf(
		`CREATE SCHEMA IF NOT EXISTS "%s"`,
		schema,
	))
	if err != nil {
		return fmt.Errorf("create schema: %w", err)
	}

	_, err = pool.Exec(ctx, fmt.Sprintf(`
		CREATE TABLE IF NOT EXISTS "%s".schema_migrations (
			version BIGINT PRIMARY KEY,
			name VARCHAR(255) NOT NULL,
			applied_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
		)
	`, schema))
	if err != nil {
		return fmt.Errorf("create migration table: %w", err)
	}

	return nil
}

func loadMigrations() ([]Migration, error) {
	entries, err := fs.ReadDir(migrationFiles, "migrations")
	if err != nil {
		return nil, err
	}

	var migrations []Migration

	for _, entry := range entries {
		if entry.IsDir() {
			continue
		}

		filename := entry.Name()
		matches := migrationPattern.FindStringSubmatch(filename)

		if matches == nil {
			continue
		}

		version, err := strconv.ParseInt(matches[1], 10, 64)
		if err != nil {
			return nil, fmt.Errorf("invalid migration version %s: %w", filename, err)
		}

		content, err := migrationFiles.ReadFile(
			filepath.ToSlash(filepath.Join("migrations", filename)),
		)
		if err != nil {
			return nil, fmt.Errorf("read migration %s: %w", filename, err)
		}

		migrations = append(migrations, Migration{
			Version: version,
			Name:    strings.TrimSuffix(filename, ".sql"),
			Content: string(content),
		})
	}

	sort.Slice(migrations, func(i, j int) bool {
		return migrations[i].Version < migrations[j].Version
	})

	for i := 1; i < len(migrations); i++ {
		if migrations[i-1].Version == migrations[i].Version {
			return nil, fmt.Errorf(
				"duplicate migration version: %d",
				migrations[i].Version,
			)
		}
	}

	return migrations, nil
}

func isMigrationApplied(
	ctx context.Context,
	pool *pgxpool.Pool,
	schema string,
	version int64,
) (bool, error) {
	var exists bool

	err := pool.QueryRow(ctx, fmt.Sprintf(`
		SELECT EXISTS (
			SELECT 1
			FROM "%s".schema_migrations
			WHERE version = $1
		)
	`, schema), version).Scan(&exists)

	if err != nil {
		return false, fmt.Errorf("check migration %d: %w", version, err)
	}

	return exists, nil
}

func applyMigration(
	ctx context.Context,
	pool *pgxpool.Pool,
	schema string,
	migration Migration,
) error {
	tx, err := pool.Begin(ctx)
	if err != nil {
		return fmt.Errorf("begin migration %d: %w", migration.Version, err)
	}
	defer tx.Rollback(ctx)

	if _, err := tx.Exec(ctx, migration.Content); err != nil {
		return fmt.Errorf("execute migration %s: %w", migration.Name, err)
	}

	_, err = tx.Exec(ctx, fmt.Sprintf(`
		INSERT INTO "%s".schema_migrations (version, name)
		VALUES ($1, $2)
	`, schema), migration.Version, migration.Name)
	if err != nil {
		return fmt.Errorf("record migration %s: %w", migration.Name, err)
	}

	if err := tx.Commit(ctx); err != nil {
		return fmt.Errorf("commit migration %s: %w", migration.Name, err)
	}

	return nil
}
