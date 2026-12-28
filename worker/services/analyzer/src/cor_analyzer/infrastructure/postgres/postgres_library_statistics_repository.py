
from psycopg.rows import dict_row

from cor_analyzer.infrastructure.postgres.postgres_connection import (
    PostgresConnection,
)


class PostgresLibraryStatisticsRepository:

    _FEATURES_QUERY = """
        WITH feature_values AS (
            SELECT
                values_table.feature_name,
                values_table.value
            FROM track_analysis ta
            CROSS JOIN LATERAL (
                VALUES
                    ('bpm', ta.bpm),
                    ('danceability', ta.danceability),
                    ('integrated_loudness', ta.integrated_loudness),
                    ('loudness_range', ta.loudness_range),
                    ('dynamic_complexity', ta.dynamic_complexity),
                    ('brightness', ta.brightness),
                    ('bass_ratio', ta.bass_ratio),
                    ('onset_rate', ta.onset_rate)
            ) AS values_table(feature_name, value)
            WHERE ta.status = 'COMPLETED'
              AND values_table.value IS NOT NULL
              AND values_table.value NOT IN (
                  'NaN'::DOUBLE PRECISION,
                  'Infinity'::DOUBLE PRECISION,
                  '-Infinity'::DOUBLE PRECISION
              )
        )
        SELECT
            feature_name,
            COUNT(*)::INTEGER AS track_count,
            MIN(value) AS min_value,
            percentile_cont(
                ARRAY[0.05, 0.10, 0.25, 0.50, 0.75, 0.90, 0.95]
            ) WITHIN GROUP (ORDER BY value) AS quantiles,
            MAX(value) AS max_value,
            NOW() AS calculated_at
        FROM feature_values
        GROUP BY feature_name
    """

    _REPLACE_STATISTICS_QUERY = """
        INSERT INTO library_feature_statistics (
            feature_name,
            track_count,
            min_value,
            p05,
            p10,
            q1,
            median,
            q3,
            p90,
            p95,
            max_value,
            calculated_at
        )
        VALUES (
            %(feature_name)s,
            %(track_count)s,
            %(min_value)s,
            %(p05)s,
            %(p10)s,
            %(q1)s,
            %(median)s,
            %(q3)s,
            %(p90)s,
            %(p95)s,
            %(max_value)s,
            %(calculated_at)s
        )
    """

    def __init__(self, connection: PostgresConnection) -> None:
        self._connection = connection

    def recalculate_if_dirty(self) -> bool:
        with self._connection.pool.connection() as conn:
            with conn.transaction():

                # Serialize recalculation attempts.
                state = conn.execute(
                    """
                    SELECT requested_version, calculated_version
                    FROM library_statistics_state
                    WHERE id = 1
                    FOR UPDATE
                    """
                ).fetchone()

                if state is None:
                    raise RuntimeError(
                        "Library statistics state row is missing"
                    )

                requested_version, calculated_version = state

                if requested_version == calculated_version:
                    return False

                # Calculate all feature distributions.
                with conn.cursor(row_factory=dict_row) as cursor:
                    cursor.execute(self._FEATURES_QUERY)
                    rows = cursor.fetchall()

                # Replace previous statistics atomically.
                conn.execute(
                    "DELETE FROM library_feature_statistics"
                )

                if rows:
                    statistics = []

                    for row in rows:
                        quantiles = row["quantiles"]

                        statistics.append({
                            "feature_name": row["feature_name"],
                            "track_count": row["track_count"],
                            "min_value": row["min_value"],
                            "p05": quantiles[0],
                            "p10": quantiles[1],
                            "q1": quantiles[2],
                            "median": quantiles[3],
                            "q3": quantiles[4],
                            "p90": quantiles[5],
                            "p95": quantiles[6],
                            "max_value": row["max_value"],
                            "calculated_at": row["calculated_at"],
                        })

                    with conn.cursor() as cursor:
                        cursor.executemany(
                            self._REPLACE_STATISTICS_QUERY,
                            statistics,
                        )

                # Mark only the version we actually calculated.
                conn.execute(
                    """
                    UPDATE library_statistics_state
                    SET calculated_version = %(version)s,
                        updated_at = NOW()
                    WHERE id = 1
                    """,
                    {"version": requested_version},
                )

                return True
