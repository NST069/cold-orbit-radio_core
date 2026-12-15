from contextlib import AbstractContextManager
from pathlib import Path
from typing import Protocol


class AudioStorage(Protocol):
    def download(
        self,
        storage_key: str,
    ) -> AbstractContextManager[Path]: ...