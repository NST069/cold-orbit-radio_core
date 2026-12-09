from psycopg_pool import ConnectionPool
from psycopg.conninfo import make_conninfo

from cor_analyzer.infrastructure.postgres.postgres_config import PostgresConfig


class PostgresConnection:
    def __init__(self, config: PostgresConfig) -> None:
        self._config = config
        self._pool: ConnectionPool | None = None

    def open(self) -> None:
        if self._pool is not None:
            return

        conninfo = make_conninfo(
            host=self._config.host,
            port=self._config.port,
            dbname=self._config.database,
            user=self._config.user,
            password=self._config.password,
        )

        self._pool = ConnectionPool(
            conninfo,
            min_size=self._config.min_pool_size,
            max_size=self._config.max_pool_size,
            open=True,
        )

    def close(self) -> None:
        if self._pool is None:
            return

        self._pool.close()
        self._pool = None

    @property
    def pool(self) -> ConnectionPool:
        if self._pool is None:
            raise RuntimeError("PostgreSQL connection pool is not open")

        return self._pool