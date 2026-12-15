import boto3
from botocore.client import BaseClient

from cor_analyzer.infrastructure.s3.s3_config import S3Config


class S3Connection:

    def __init__(self, config: S3Config) -> None:
        self._config = config
        self._client: BaseClient | None = None

    def open(self) -> None:
        if self._client is not None:
            return

        self._client = boto3.client(
            "s3",
            endpoint_url=self._config.endpoint,
            aws_access_key_id=self._config.access_key,
            aws_secret_access_key=self._config.secret_key,
        )

    def close(self) -> None:
        if self._client is None:
            return

        self._client.close()
        self._client = None

    @property
    def client(self) -> BaseClient:
        if self._client is None:
            raise RuntimeError("S3 connection is not open")

        return self._client