package strategy

import (
	"context"

	domain "cor-dj/internal/domain/strategy"
)

type LibraryStatisticsRepository interface {
	Find(ctx context.Context) (*domain.LibraryStatistics, error)
}
