from dataclasses import dataclass
import os


@dataclass(frozen=True)
class S3Config:
    endpoint: str
    access_key: str
    secret_key: str
    bucket: str

    @classmethod
    def from_env(cls) -> "S3Config":
        return cls(
            endpoint=os.environ["STORAGE_ENDPOINT"],
            access_key=os.environ["STORAGE_ACCESS_KEY"],
            secret_key=os.environ["STORAGE_SECRET_KEY"],
            bucket=os.environ["STORAGE_BUCKET"],
        )