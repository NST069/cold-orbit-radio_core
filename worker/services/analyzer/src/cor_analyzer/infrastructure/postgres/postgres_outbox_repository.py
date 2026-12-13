from datetime import timedelta
from uuid import UUID

from psycopg.rows import dict_row

from cor_analyzer.domain.models.outbox_event import OutboxEvent
from cor_analyzer.domain.models.claimed_outbox_event import ClaimedOutboxEvent
from cor_analyzer.domain.ports.outbox_repository import OutboxRepository
from cor_analyzer.infrastructure.postgres.postgres_connection import PostgresConnection


class PostgresOutboxRepository(OutboxRepository):
    def __init__(self, connection: PostgresConnection) -> None:
        self._connection = connection

    def claim_batch(
        self,
        batch_size: int,
        claim_timeout: timedelta,
    ) -> list[ClaimedOutboxEvent]:
        query = """
            WITH candidates AS (
                SELECT id
                FROM analysis_outbox
                WHERE published_at IS NULL
                  AND (
                      claimed_until IS NULL
                      OR claimed_until <= NOW()
                  )
                ORDER BY created_at
                LIMIT %(batch_size)s
                FOR UPDATE SKIP LOCKED
            ),
            claimed AS (
                UPDATE analysis_outbox AS outbox
                SET claimed_until = NOW() + %(claim_timeout)s,
                    claim_token = gen_random_uuid(),
                    attempt_count = attempt_count + 1
                FROM candidates
                WHERE outbox.id = candidates.id
                RETURNING
                    outbox.id,
                    outbox.event_type,
                    outbox.destination,
                    outbox.aggregate_id,
                    outbox.payload,
                    outbox.created_at,
                    outbox.claim_token
            )
            SELECT *
            FROM claimed
            ORDER BY created_at
        """

        params = {
            "batch_size": batch_size,
            "claim_timeout": claim_timeout,
        }

        with self._connection.pool.connection() as conn:
            with conn.cursor(row_factory=dict_row) as cursor:
                rows = cursor.execute(query, params).fetchall()

        return [
            ClaimedOutboxEvent(
                event=OutboxEvent(
                    event_id=row["id"],
                    event_type=row["event_type"],
                    destination=row["destination"],
                    aggregate_id=row["aggregate_id"],
                    payload=row["payload"],
                    created_at=row["created_at"],
                ),
                claim_token=row["claim_token"],
            )
            for row in rows
        ]

    def mark_published(
        self,
        event_id: UUID,
        claim_token: UUID,
    ) -> bool:
        query = """
            UPDATE analysis_outbox
            SET published_at = NOW(),
                claimed_until = NULL,
                claim_token = NULL,
                last_error = NULL
            WHERE id = %(event_id)s
              AND claim_token = %(claim_token)s
              AND published_at IS NULL
        """

        params = {
            "event_id": event_id,
            "claim_token": claim_token,
        }

        with self._connection.pool.connection() as conn:
            cursor = conn.execute(query, params)
            return cursor.rowcount == 1

    def mark_failed(
        self,
        event_id: UUID,
        claim_token: UUID,
        error: str,
    ) -> None:
        query = """
            UPDATE analysis_outbox
            SET claimed_until = NULL,
                claim_token = NULL,
                last_error = %(error)s
            WHERE id = %(event_id)s
              AND claim_token = %(claim_token)s
              AND published_at IS NULL
        """

        params = {
            "event_id": event_id,
            "claim_token": claim_token,
            "error": error,
        }

        with self._connection.pool.connection() as conn:
            conn.execute(query, params)