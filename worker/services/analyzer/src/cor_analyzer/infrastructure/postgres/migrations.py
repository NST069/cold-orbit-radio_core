
import hashlib
import re
from pathlib import Path

from psycopg import Connection
from psycopg.rows import dict_row

from cor_analyzer.infrastructure.postgres.postgres_connection import PostgresConnection


class MigrationRunner:
    _FILENAME_PATTERN = re.compile(
        r"^(?P<version>\d{3,})_(?P<name>[a-z0-9][a-z0-9_]*)\.sql$"
    )

    # Reserved advisory lock key for Analyzer migrations.
    _LOCK_KEY = (1129273921, 1)

    def __init__(
        self,
        connection: PostgresConnection,
        migrations_dir: Path,
    ) -> None:
        self._connection = connection
        self._migrations_dir = migrations_dir

    def run(self) -> int:
        migrations = self._load_migrations()

        with self._connection.pool.connection() as conn:
            self._acquire_lock(conn)

            try:
                self._create_migrations_table(conn)
                applied = self._load_applied_migrations(conn)

                self._validate_applied_migrations(migrations, applied)

                pending = [
                    migration
                    for migration in migrations
                    if migration["version"] not in applied
                ]

                for migration in pending:
                    self._apply_migration(conn, migration)

                return len(pending)

            finally:
                self._release_lock(conn)

    def _load_migrations(self) -> list[dict]:
        if not self._migrations_dir.is_dir():
            raise FileNotFoundError(self._migrations_dir)

        migrations = []
        versions = set()

        for path in self._migrations_dir.glob("*.sql"):
            match = self._FILENAME_PATTERN.fullmatch(path.name)

            if match is None:
                raise ValueError(f"Invalid migration filename: {path.name}")

            version = match.group("version")
            version_number = int(version)

            if version_number in versions:
                raise ValueError(f"Duplicate migration version: {version}")

            versions.add(version_number)

            content = path.read_bytes()

            if not content.strip():
                raise ValueError(f"Empty migration file: {path.name}")

            migrations.append(
                {
                    "version": version,
                    "filename": path.name,
                    "sql": content.decode("utf-8"),
                    "checksum": hashlib.sha256(content).hexdigest(),
                }
            )

        return sorted(migrations, key=lambda item: int(item["version"]))

    def _acquire_lock(self, conn: Connection) -> None:
        conn.execute(
            "SELECT pg_advisory_lock(%s, %s)",
            self._LOCK_KEY,
        )
        conn.commit()

    def _release_lock(self, conn: Connection) -> None:
        cursor = conn.execute(
            "SELECT pg_advisory_unlock(%s, %s)",
            self._LOCK_KEY,
        )

        unlocked = cursor.fetchone()[0]
        conn.commit()

        if not unlocked:
            raise RuntimeError("Failed to release migration lock")

    def _create_migrations_table(self, conn: Connection) -> None:
        with conn.transaction():
            conn.execute(
                """
                CREATE TABLE IF NOT EXISTS analyzer_schema_migrations (
                    version VARCHAR(32) PRIMARY KEY,
                    filename VARCHAR(255) NOT NULL,
                    checksum VARCHAR(64) NOT NULL,
                    applied_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
                )
                """
            )

    def _load_applied_migrations(self, conn: Connection) -> dict:
        with conn.transaction():
            with conn.cursor(row_factory=dict_row) as cursor:
                cursor.execute(
                    """
                    SELECT version, filename, checksum
                    FROM analyzer_schema_migrations
                    """
                )

                rows = cursor.fetchall()

        return {
            row["version"]: {
                "filename": row["filename"],
                "checksum": row["checksum"],
            }
            for row in rows
        }

    def _validate_applied_migrations(
        self,
        migrations: list[dict],
        applied: dict,
    ) -> None:
        available = {
            migration["version"]: migration
            for migration in migrations
        }

        for version, record in applied.items():
            migration = available.get(version)

            if migration is None:
                raise RuntimeError(
                    f"Applied migration file is missing: {record['filename']}"
                )

            if migration["filename"] != record["filename"]:
                raise RuntimeError(
                    f"Migration filename changed: {record['filename']}"
                )

            if migration["checksum"] != record["checksum"]:
                raise RuntimeError(
                    f"Migration checksum mismatch: {record['filename']}"
                )

    def _apply_migration(
        self,
        conn: Connection,
        migration: dict,
    ) -> None:
        with conn.transaction():
            conn.execute(migration["sql"], prepare=False)

            conn.execute(
                """
                INSERT INTO analyzer_schema_migrations (
                    version,
                    filename,
                    checksum
                )
                VALUES (%s, %s, %s)
                """,
                (
                    migration["version"],
                    migration["filename"],
                    migration["checksum"],
                ),
            )
