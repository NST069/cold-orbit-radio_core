from dataclasses import asdict
from datetime import timedelta
from uuid import UUID, uuid4

from psycopg.rows import dict_row
from psycopg.types.json import Jsonb

from cor_analyzer.domain.enums.analysis_status import AnalysisStatus
from cor_analyzer.domain.enums.analysis_error_code import AnalysisErrorCode
from cor_analyzer.domain.models.analysis_result import AnalysisResult
from cor_analyzer.domain.models.analysis_status_event import AnalysisStatusEvent
from cor_analyzer.domain.models.retry_task import RetryTask
from cor_analyzer.domain.ports.analysis_repository import AnalysisRepository
from cor_analyzer.infrastructure.postgres.postgres_connection import PostgresConnection

_EVENT_TYPE = "TRACK_ANALYSIS_STATUS_CHANGED"


class PostgresAnalysisRepository(AnalysisRepository):
    def __init__(self, connection: PostgresConnection) -> None:
        self._connection = connection

    def create_analysis(
        self,
        track_file_id: UUID,
        audio_hash: str,
        analysis_profile: str,
        analyzer_version: str,
    ) -> None:
        query = """
            INSERT INTO track_analysis (
                track_file_id,
                audio_hash,
                analysis_profile,
                analyzer_version,
                status
            )
            VALUES (
                %(track_file_id)s,
                %(audio_hash)s,
                %(analysis_profile)s,
                %(analyzer_version)s,
                %(pending)s
            )
            ON CONFLICT (track_file_id)
            DO UPDATE SET
                audio_hash = EXCLUDED.audio_hash,
                analysis_profile = EXCLUDED.analysis_profile,
                analyzer_version = EXCLUDED.analyzer_version,
                duration_seconds = NULL,
                sample_rate = NULL,
                channels = NULL,
                bit_rate = NULL,
                codec = NULL,
                bpm = NULL,
                bpm_confidence = NULL,
                key = NULL,
                scale = NULL,
                key_strength = NULL,
                status = EXCLUDED.status,
                attempt_count = 0,
                error_code = NULL,
                error_message = NULL,
                next_retry_at = NULL,
                retry_claimed_until = NULL,
                processing_started_at = NULL,
                analyzed_at = NULL,
                updated_at = NOW()
            WHERE (
                track_analysis.audio_hash,
                track_analysis.analysis_profile,
                track_analysis.analyzer_version
            ) IS DISTINCT FROM (
                EXCLUDED.audio_hash,
                EXCLUDED.analysis_profile,
                EXCLUDED.analyzer_version
            )
        """

        params = {
            "track_file_id": track_file_id,
            "audio_hash": audio_hash,
            "analysis_profile": analysis_profile,
            "analyzer_version": analyzer_version,
            "pending": AnalysisStatus.PENDING,
        }

        with self._connection.pool.connection() as conn:
            conn.execute(query, params)

    def mark_processing(
            self, 
            track_file_id: UUID, 
            max_attempts: int
        ) -> bool:
        query = """
            UPDATE track_analysis
            SET status = %(processing)s,
                processing_started_at = NOW(),
                updated_at = NOW(),
                attempt_count = attempt_count + 1,
                retry_claimed_until = NULL,
                error_code = NULL,
                error_message = NULL
            WHERE track_file_id = %(track_file_id)s
              AND (
                  status = %(pending)s
                  AND attempt_count < %(max_attempts)s
                  OR (
                      status = %(failed)s
                      AND attempt_count < %(max_attempts)s
                      AND next_retry_at IS NOT NULL 
                      AND next_retry_at <= NOW()
                  )
                  OR (
                    status = %(processing)s
                    AND attempt_count < %(max_attempts)s
                    AND processing_started_at <= NOW() - INTERVAL '30 minutes'
                  )
              )
        """

        params = {
            "track_file_id": track_file_id,
            "processing": AnalysisStatus.PROCESSING,
            "pending": AnalysisStatus.PENDING,
            "failed": AnalysisStatus.FAILED,
            "max_attempts": max_attempts
        }

        with self._connection.pool.connection() as conn:
            cursor = conn.execute(query, params)
            return cursor.rowcount == 1

    def complete_analysis(
        self,
        result: AnalysisResult,
        event: AnalysisStatusEvent,
    ) -> None:
        query = """
            UPDATE track_analysis
            SET duration_seconds = %(duration_seconds)s,
                sample_rate = %(sample_rate)s,
                channels = %(channels)s,
                bit_rate = %(bit_rate)s,
                codec = %(codec)s,
                bpm = %(bpm)s,
                bpm_confidence = %(bpm_confidence)s,
                key = %(key)s,
                scale = %(scale)s,
                key_strength = %(key_strength)s,
                status = %(completed)s,
                processing_started_at = NULL,
                analyzed_at = NOW(),
                updated_at = NOW(),
                error_code = NULL,
                error_message = NULL,
                retry_claimed_until = NULL,
                next_retry_at = NULL
            WHERE track_file_id = %(track_file_id)s
              AND status = %(processing)s
        """

        params = {
            **asdict(result),
            "completed": AnalysisStatus.COMPLETED,
            "processing": AnalysisStatus.PROCESSING,
        }

        with self._connection.pool.connection() as conn:
            with conn.transaction():
                cursor = conn.execute(query, params)

                if cursor.rowcount != 1:
                    raise RuntimeError(
                        f"Cannot complete analysis for track file "
                        f"{result.track_file_id}"
                    )

                self._insert_status_event(conn, event)

    def fail_analysis(
        self,
        track_file_id: UUID,
        error_code: AnalysisErrorCode,
        error_message: str,
        max_attempts: int,
        base_delay: timedelta,
        event: AnalysisStatusEvent,
    ) -> None:
        query = """
            UPDATE track_analysis
            SET status = %(failed)s,
                error_code = %(error_code)s,
                error_message = %(error_message)s,
                next_retry_at = CASE
                    WHEN %(error_code)s = %(hash_mismatch)s THEN NULL
                    WHEN attempt_count < %(max_attempts)s
                    THEN NOW() + (
                        %(base_delay)s * POWER(2, attempt_count - 1)
                    )
                    ELSE NULL
                END,
                processing_started_at = NULL,
                retry_claimed_until = NULL,
                updated_at = NOW()
            WHERE track_file_id = %(track_file_id)s
              AND status = %(processing)s
        """

        params = {
            "track_file_id": track_file_id,
            "failed": AnalysisStatus.FAILED,
            "error_code": error_code,
            "error_message": error_message,
            "max_attempts": max_attempts,
            "base_delay": base_delay,
            "hash_mismatch": AnalysisErrorCode.HASH_MISMATCH,
            "processing": AnalysisStatus.PROCESSING,
        }

        with self._connection.pool.connection() as conn:
            with conn.transaction():
                cursor = conn.execute(query, params)

                if cursor.rowcount != 1:
                    raise RuntimeError(
                        f"Cannot mark analysis as failed for track file "
                        f"{track_file_id}"
                    )

                self._insert_status_event(conn, event)

    def recover_stuck_analyses(self, max_attempts: int) -> int:
        query = """
            UPDATE track_analysis
            SET status = %(failed)s,
                error_code = %(error_code)s,
                error_message = %(error_message)s,
                next_retry_at = NULL,
                retry_claimed_until = NULL,
                processing_started_at = NULL,
                updated_at = NOW()
            WHERE status = %(processing)s
                AND attempt_count >= %(max_attempts)s
                AND processing_started_at <= NOW() - INTERVAL '30 minutes'
        """

        params = {
            "failed": AnalysisStatus.FAILED,
            "processing": AnalysisStatus.PROCESSING,
            "max_attempts": max_attempts,
            "error_code": AnalysisErrorCode.MAX_ATTEMPTS_EXCEEDED,
            "error_message": AnalysisErrorCode.MAX_ATTEMPTS_EXCEEDED.message
        }

        with self._connection.pool.connection() as conn:
            cursor = conn.execute(query, params)
            return cursor.rowcount

    def claim_due_retries(
        self,
        batch_size: int,
        claim_timeout: timedelta,
    ) -> list[RetryTask]:
        query = """
            WITH due AS (
                SELECT
                    ta.track_file_id,
                    tf.storage_key,
                    ta.audio_hash
                FROM track_analysis ta
                JOIN track_files tf
                    ON tf.id = ta.track_file_id
                WHERE ta.status = 'FAILED'
                AND ta.next_retry_at <= NOW()
                AND (
                    ta.retry_claimed_until IS NULL
                    OR ta.retry_claimed_until <= NOW()
                )
                AND tf.storage_key IS NOT NULL
                ORDER BY ta.next_retry_at
                LIMIT %s
                FOR UPDATE OF ta SKIP LOCKED
            ),
            claimed AS (
                UPDATE track_analysis ta
                SET
                    retry_claimed_until = NOW() + %s,
                    updated_at = NOW()
                FROM due
                WHERE ta.track_file_id = due.track_file_id
                RETURNING ta.track_file_id
            )
            SELECT
                due.track_file_id,
                due.storage_key,
                due.audio_hash
            FROM due
            JOIN claimed
                ON claimed.track_file_id = due.track_file_id
        """

        with self._connection.pool.connection() as conn:
            with conn.cursor(row_factory=dict_row) as cursor:
                rows = cursor.execute(
                    query,
                    (batch_size, claim_timeout),
                ).fetchall()

        return [
            RetryTask(
                track_file_id=row["track_file_id"],
                storage_key=row["storage_key"],
                audio_hash=row["audio_hash"],
            )
            for row in rows
        ]

    def release_retry_claim(self, track_file_id: UUID) -> None:
        query = """
            UPDATE track_analysis
            SET
                retry_claimed_until = NULL,
                updated_at = NOW()
            WHERE track_file_id = %s
            AND status = 'FAILED'
        """

        with self._connection.pool.connection() as conn:
            conn.execute(query, (track_file_id,))

    @staticmethod
    def _serialize_status_event(event: AnalysisStatusEvent) -> dict:
        payload = {
            "trackFileId": str(event.track_file_id),
            "audioHash": event.audio_hash,
            "status": event.status.value,
        }

        if event.error_code is not None:
            payload["errorCode"] = event.error_code.value

        if event.error_message is not None:
            payload["errorMessage"] = event.error_message

        return payload


    def _insert_status_event(
        self,
        conn,
        event: AnalysisStatusEvent,
    ) -> None:
        query = """
            INSERT INTO analysis_outbox (
                id,
                event_type,
                aggregate_id,
                payload
            )
            VALUES (
                %(id)s,
                %(event_type)s,
                %(aggregate_id)s,
                %(payload)s
            )
        """

        conn.execute(
            query,
            {
                "id": uuid4(),
                "event_type": _EVENT_TYPE,
                "aggregate_id": event.track_file_id,
                "payload": Jsonb(self._serialize_status_event(event)),
            },
        )