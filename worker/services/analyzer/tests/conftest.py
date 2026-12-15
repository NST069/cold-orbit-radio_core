import pytest
from testcontainers.community.postgres import PostgresContainer


@pytest.fixture(scope="session")
def postgres_container():
    with PostgresContainer(
        "postgres:16",
        username="analyzer_test",
        password="analyzer_test",
        dbname="coradio_test",
    ) as postgres:
        yield postgres


@pytest.fixture(scope="session")
def postgres_dsn(postgres_container) -> str:
    return postgres_container.get_connection_url().replace(
        "postgresql+psycopg2://",
        "postgresql://",
    )