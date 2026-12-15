import psycopg


def test_database_connection(
        postgres_container,
        postgres_dsn: str
    ) -> None:
    print("DSN:", postgres_dsn)
    print("Container host:", postgres_container.get_container_host_ip())
    print("Mapped port:", postgres_container.get_exposed_port(5432))
    print("Container logs:", postgres_container.get_logs())

    with psycopg.connect(postgres_dsn) as conn:
        result = conn.execute("SELECT 1").fetchone()

    assert result == (1,)