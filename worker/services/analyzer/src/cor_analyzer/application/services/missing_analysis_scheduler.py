import logging
from threading import Event

from cor_analyzer.application.services.schedule_missing_analyses import ScheduleMissingAnalyses


logger = logging.getLogger(__name__)


class MissingAnalysisScheduler:
    def __init__(
        self,
        service: ScheduleMissingAnalyses,
        interval_seconds: int,
        batch_size: int,
    ) -> None:
        self._service = service
        self._interval_seconds = interval_seconds
        self._batch_size = batch_size

    def run(self, stop_event: Event) -> None:
        logger.debug("Missing analysis scheduler started")

        while not stop_event.is_set():
            try:
                self.run_once(stop_event)
            except Exception:
                logger.exception("Missing analysis scheduler iteration failed")

            stop_event.wait(self._interval_seconds)

        logger.debug("Missing analysis scheduler stopped")

    def run_once(self, stop_event: Event) -> int:
        total = 0

        while not stop_event.is_set():
            scheduled = self._service.execute(
                batch_size=self._batch_size,
            )

            total += scheduled

            logger.debug(
                "Missing analyses scheduled: batch=%s total=%s",
                scheduled,
                total,
            )

            if scheduled < self._batch_size:
                break

        logger.info(
            "Missing analysis scheduling completed: total=%s",
            total,
        )

        return total