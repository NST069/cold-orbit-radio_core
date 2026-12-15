
import redis

from cor_analyzer.infrastructure.redis.redis_config import RedisConfig


class RedisConnection:
    def __init__(self, config: RedisConfig) -> None:
        self._config = config
        self._client: redis.Redis | None = None

    def open(self) -> None:
        if self._client is not None:
            return

        self._client = redis.Redis(
            host=self._config.host,
            port=self._config.port,
            username=self._config.username,
            password=self._config.password,
            max_connections=self._config.max_connections,
            socket_timeout=10.0,
            socket_connect_timeout=5.0,
            health_check_interval=30,
            decode_responses=True,
        )

    def close(self) -> None:
        if self._client is None:
            return

        self._client.close()
        self._client = None

    @property
    def client(self) -> redis.Redis:
        if self._client is None:
            raise RuntimeError("Redis connection is not open")

        return self._client
