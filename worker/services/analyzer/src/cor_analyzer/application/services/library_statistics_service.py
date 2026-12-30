import logging

from cor_analyzer.infrastructure.postgres.postgres_library_statistics_repository import (
    PostgresLibraryStatisticsRepository,
)

logger = logging.getLogger(__name__)


class LibraryStatisticsService:

    def __init__(
        self,
        repository: PostgresLibraryStatisticsRepository,
    ) -> None:
        self._repository = repository

    def execute(self) -> None:
        recalculated = self._repository.recalculate_if_dirty()

        if recalculated:
            logger.info("Library feature statistics recalculated")