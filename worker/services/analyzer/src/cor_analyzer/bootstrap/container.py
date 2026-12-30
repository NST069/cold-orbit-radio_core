from pathlib import Path
from datetime import timedelta
from threading import Event, Thread
import logging

from cor_analyzer.application.services.analyze_track_service import AnalyzeTrackService

from cor_analyzer.bootstrap.config.config_loader import load_config

from cor_analyzer.infrastructure.postgres.postgres_config import PostgresConfig
from cor_analyzer.infrastructure.postgres.postgres_connection import PostgresConnection
from cor_analyzer.infrastructure.postgres.migrations import MigrationRunner
from cor_analyzer.infrastructure.postgres.postgres_analysis_repository import PostgresAnalysisRepository
from cor_analyzer.application.services.outbox_publisher import OutboxPublisher
from cor_analyzer.infrastructure.postgres.postgres_outbox_repository import PostgresOutboxRepository

from cor_analyzer.infrastructure.redis.redis_config import RedisConfig
from cor_analyzer.infrastructure.redis.redis_connection import RedisConnection
from cor_analyzer.infrastructure.redis.stream_consumer import RedisStreamConsumer
from cor_analyzer.infrastructure.redis.stream_publisher import RedisStreamPublisher
from cor_analyzer.infrastructure.redis.analysis_request_publisher import RedisAnalysisRequestPublisher
from cor_analyzer.application.services.retry_scheduler import RetryScheduler
from cor_analyzer.application.services.schedule_missing_analyses import ScheduleMissingAnalyses
from cor_analyzer.application.services.missing_analysis_scheduler import MissingAnalysisScheduler
from cor_analyzer.infrastructure.postgres.postgres_library_statistics_repository import PostgresLibraryStatisticsRepository
from cor_analyzer.application.services.library_statistics_worker import LibraryStatisticsWorker
from cor_analyzer.application.services.library_statistics_service import LibraryStatisticsService

from cor_analyzer.infrastructure.s3.s3_audio_storage import S3AudioStorage
from cor_analyzer.infrastructure.s3.s3_connection import S3Connection
from cor_analyzer.infrastructure.s3.s3_config import S3Config

from cor_analyzer.infrastructure.audio.essentia_analyzer import EssentiaAnalyzer


logger = logging.getLogger(__name__)


class Container:
    def __init__(self) -> None:
        self.config = load_config(Path("application.yml"))

        self.postgres = PostgresConnection(PostgresConfig.from_env())
        self.redis = RedisConnection(RedisConfig.from_env())

        self.repository = PostgresAnalysisRepository(
            connection=self.postgres,
            request_event_type=self.config.redis_stream.event_type,
            request_destination=self.config.redis_stream.name,
            status_event_type=self.config.redis_status_stream.event_type,
            status_destination=self.config.redis_status_stream.name,
        )
        self.outbox_repository = PostgresOutboxRepository(self.postgres)

        self.s3config = S3Config.from_env()
        self.s3connection = S3Connection(self.s3config)
        self.storage = S3AudioStorage(
            connection=self.s3connection,
            bucket=self.s3config.bucket,
        )

        self.analyzer = EssentiaAnalyzer()

        self.publisher = RedisStreamPublisher(
            connection=self.redis,
            stream_name=self.config.redis_stream.name,
        )

        self.status_stream_publisher = RedisStreamPublisher(
            connection=self.redis,
            stream_name=self.config.redis_status_stream.name,
        )

        self.analysis_request_publisher = RedisAnalysisRequestPublisher(
            event_type=self.config.redis_stream.event_type,
            publisher=self.publisher,
        )

        self.status_stream_publisher = RedisStreamPublisher(
            connection=self.redis,
            stream_name=self.config.redis_status_stream.name,
        )

        self.outbox_publisher = OutboxPublisher(
            repository=self.outbox_repository,
            publishers={
                self.config.redis_stream.name: self.publisher,
                self.config.redis_status_stream.name: self.status_stream_publisher,
            },
            batch_size=self.config.outbox_config.batch_size,
            claim_timeout=timedelta(
                seconds=self.config.outbox_config.claim_timeout_seconds,
            ),
        )

        self.analyze_track_service = AnalyzeTrackService(
            repository=self.repository,
            storage=self.storage,
            analyzer=self.analyzer,
            analysis_profile=self.config.analysis.profile,
            analyzer_version=self.config.analysis.version,
            max_attempts=self.config.analysis.max_attempts,
            base_delay=timedelta(
                seconds=self.config.analysis.retry_delay_seconds,
            ),
        )

        self.consumer = RedisStreamConsumer(
            connection=self.redis,
            config=self.config.redis_stream,
            analyze_track_service=self.analyze_track_service,
        )

        self.retry_scheduler = RetryScheduler(
            repository=self.repository,
            publisher=self.analysis_request_publisher,
            interval=timedelta(
                seconds=self.config.retry_scheduler.interval_seconds,
            ),
            batch_size=self.config.retry_scheduler.batch_size,
            claim_timeout=timedelta(
                seconds=self.config.retry_scheduler.claim_timeout_seconds,
            ),
        )

        self.schedule_missing_analyses = ScheduleMissingAnalyses(
            repository=self.repository,
            analysis_profile=self.config.analysis.profile,
            analyzer_version=self.config.analysis.version,
        )

        self.missing_analysis_scheduler = MissingAnalysisScheduler(
            service=self.schedule_missing_analyses,
            interval_seconds=self.config.missing_analysis_scheduler.interval_seconds,
            batch_size=self.config.missing_analysis_scheduler.batch_size,
        )

        self.outbox_stop_event = Event()
        self.outbox_thread = Thread(
            target=self._run_outbox_publisher,
            name="outbox-publisher",
            daemon=True,
        )

        self.scheduler_stop_event = Event()
        self.scheduler_thread = Thread(
            target=self.retry_scheduler.run,
            args=(self.scheduler_stop_event,),
            name="retry-scheduler",
            daemon=True,
        )
        self.missing_analysis_scheduler_thread = Thread(
            target=self.missing_analysis_scheduler.run,
            args=(self.scheduler_stop_event,),
            name="missing-analysis-scheduler",
            daemon=True,
        )

        self.library_statistics_repository = PostgresLibraryStatisticsRepository(
            connection=self.postgres,
        )

        self.library_statistics_service = LibraryStatisticsService(
            repository=self.library_statistics_repository,
        )

        self.library_statistics_worker = LibraryStatisticsWorker(
            service=self.library_statistics_service,
            interval_seconds=60,
        )

        self.library_statistics_thread = Thread(
            target=self.library_statistics_worker.run,
            args=(self.scheduler_stop_event,),
            name="library-statistics-worker",
            daemon=True,
        )

    def open(self) -> None:
        self.postgres.open()
        self.run_migrations()
        self.redis.open()
        logger.debug("Redis client created")

        self.redis.client.ping()
        logger.debug("Redis connection established")

        self.s3connection.open()
        logger.debug("S3 connection established")

        self.scheduler_thread.start()
        self.missing_analysis_scheduler_thread.start()
        self.library_statistics_thread.start()
        self.outbox_thread.start()

    def close(self) -> None:
        self.scheduler_stop_event.set()
        self.outbox_stop_event.set()
        self.consumer.close()

        if self.scheduler_thread.is_alive():
            self.scheduler_thread.join(timeout=10)

        if self.missing_analysis_scheduler_thread.is_alive():
            self.missing_analysis_scheduler_thread.join(timeout=10)

        if self.library_statistics_thread.is_alive():
            self.library_statistics_thread.join(timeout=10)

        if self.outbox_thread.is_alive():
            self.outbox_thread.join(timeout=10)

        try:
            self.redis.close()
        finally:
            try:
                self.s3connection.close()
            finally:
                self.postgres.close()

    def run_migrations(self) -> None:
        runner = MigrationRunner(
            connection=self.postgres,
            migrations_dir=Path("/app/db/migrations"),
        )

        applied = runner.run()
        logger.debug(f"Database migrations applied: {applied}")

    def _run_outbox_publisher(self) -> None:
        interval = self.config.outbox_config.poll_interval_seconds
        logger.debug(f"Outbox publisher started with interval {interval}s")

        while not self.outbox_stop_event.is_set():
            try:
                self.outbox_publisher.execute()
            except Exception:
                logger.exception("Outbox publisher execution failed")

            self.outbox_stop_event.wait(interval)