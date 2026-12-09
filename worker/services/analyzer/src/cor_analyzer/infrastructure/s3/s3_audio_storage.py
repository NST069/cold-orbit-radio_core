from contextlib import contextmanager
from pathlib import Path
from tempfile import TemporaryDirectory
from typing import Iterator

from cor_analyzer.domain.ports.audio_storage import AudioStorage
from cor_analyzer.infrastructure.s3.s3_connection import S3Connection


class S3AudioStorage(AudioStorage):

    def __init__(self, connection: S3Connection, bucket: str) -> None:
        self._connection = connection
        self._bucket = bucket

    @contextmanager
    def download(self, storage_key: str) -> Iterator[Path]:
        filename = Path(storage_key).name or "audio"

        with TemporaryDirectory(prefix="cor-analyzer-") as temp_dir:
            file_path = Path(temp_dir) / filename

            self._connection.client.download_file(
                self._bucket,
                storage_key,
                str(file_path),
            )

            yield file_path