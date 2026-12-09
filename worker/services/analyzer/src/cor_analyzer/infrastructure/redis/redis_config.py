
from dataclasses import dataclass
import os


@dataclass(frozen=True)
class RedisConfig:
    host: str
    port: int
    username: str | None
    password: str | None
    max_connections: int = 5

    @classmethod
    def from_env(cls) -> "RedisConfig":
        return cls(
            host=os.environ["REDIS_HOST"],
            port=int(os.getenv("REDIS_PORT", "6379")),
            username=os.getenv("REDIS_USERNAME") or None,
            password=os.getenv("REDIS_PASSWORD") or None,
        )
