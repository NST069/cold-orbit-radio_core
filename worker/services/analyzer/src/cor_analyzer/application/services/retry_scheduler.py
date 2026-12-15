import logging
from datetime import timedelta
from threading import Event
import uuid

from cor_analyzer.domain.ports.analysis_repository import AnalysisRepository
from cor_analyzer.domain.ports.analysis_request_publisher import (
    AnalysisRequestPublisher,
)


logger = logging.getLogger(__name__)


class RetryScheduler:

    def __init__(
        self,
        repository: AnalysisRepository,
        publisher: AnalysisRequestPublisher,
        interval: timedelta,
        batch_size: int,
        claim_timeout: timedelta,
    ) -> None:
        self._repository = repository
        self._publisher = publisher
        self._interval = interval
        self._batch_size = batch_size
        self._claim_timeout = claim_timeout

    def run(self, stop_event: Event) -> None:
        logger.debug("Retry scheduler started")

        while not stop_event.is_set():
            try:
                self.run_once()
            except Exception:
                logger.exception("Retry scheduler iteration failed")

            stop_event.wait(self._interval.total_seconds())

        logger.debug("Retry scheduler stopped")

    def run_once(self) -> None:
        tasks = self._repository.claim_due_retries(
            batch_size=self._batch_size,
            claim_timeout=self._claim_timeout,
        )

        for task in tasks:
            try:
                self._publisher.publish(task)

                logger.debug(
                    "Retry task published: track_file_id=%s",
                    task.track_file_id,
                )

            except Exception:
                logger.exception(
                    "Failed to publish retry task: track_file_id=%s",
                    task.track_file_id,
                )

                self._repository.release_retry_claim(
                    task.track_file_id,
                )