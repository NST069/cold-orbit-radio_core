package com.coradio.rotation.infrastructure.out.persistense.adapter;

import com.coradio.rotation.domain.model.TrackInfo;
import com.coradio.rotation.domain.port.out.persistence.TrackCatalogPort;
import com.coradio.rotation.infrastructure.out.persistense.mapper.TrackInfoMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class TrackCatalogAdapter implements TrackCatalogPort {

    private final JdbcClient jdbcClient;

    private final TrackInfoMapper mapper;

    @Override
    @Cacheable(
            cacheNames = "tracks",
            key = "#trackId"
    )
    public Optional<TrackInfo> findById(UUID trackId) {
        return jdbcClient.sql("""
                SELECT
                    t.id,
                    t.artist,
                    t.title,
                    '' as album, --t.album,
                    t.duration,
                    tf.storage_key,
                    ta.track_file_id AS analysis_track_file_id,
                    ta.bpm,
                    ta.bpm_confidence,
                    ta.key,
                    ta.scale,
                    ta.key_strength,
                    ta.danceability,
                    ta.integrated_loudness,
                    ta.loudness_range,
                    ta.dynamic_complexity,
                    ta.brightness,
                    ta.bass_ratio,
                    ta.onset_rate
                FROM tracks t
                JOIN track_files tf ON tf.track_id = t.id
                LEFT JOIN track_analysis ta
                    ON ta.track_file_id = tf.id
                    AND ta.status = 'COMPLETED'
                WHERE t.id = :trackId
                """)
                .param("trackId", trackId)
                .query(mapper)
                .optional();
    }

    @Override
    @Cacheable(
            cacheNames = "playableTracks",
            key = "'all'"
    )
    public List<TrackInfo> findPlayableTracks() {
        return jdbcClient.sql("""
                SELECT
                    t.id,
                    t.artist,
                    t.title,
                    '' as album, --t.album,
                    t.duration,
                    tf.storage_key,
                    ta.track_file_id AS analysis_track_file_id,
                    ta.bpm,
                    ta.bpm_confidence,
                    ta.key,
                    ta.scale,
                    ta.key_strength,
                    ta.danceability,
                    ta.integrated_loudness,
                    ta.loudness_range,
                    ta.dynamic_complexity,
                    ta.brightness,
                    ta.bass_ratio,
                    ta.onset_rate
                FROM tracks t
                JOIN track_files tf ON tf.track_id = t.id
                LEFT JOIN track_analysis ta
                    ON ta.track_file_id = tf.id
                    AND ta.status = 'COMPLETED'
                WHERE tf.status = 'READY'
                """)
                .query(mapper)
                .list();
    }

}
