import logging
from threading import Event

from cor_analyzer.application.services.library_statistics_service import (
    LibraryStatisticsService,
)

logger = logging.getLogger(__name__)


class LibraryStatisticsWorker:

    def __init__(
        self,
        service: LibraryStatisticsService,
        interval_seconds: int = 60,
    ) -> None:
        self._service = service
        self._interval_seconds = interval_seconds

    def run(self, stop_event: Event) -> None:
        logger.info("Library statistics worker started")

        while not stop_event.is_set():
            try:
                self._service.execute()
            except Exception:
                logger.exception("Library statistics recalculation failed")

            stop_event.wait(self._interval_seconds)

        logger.info("Library statistics worker stopped")