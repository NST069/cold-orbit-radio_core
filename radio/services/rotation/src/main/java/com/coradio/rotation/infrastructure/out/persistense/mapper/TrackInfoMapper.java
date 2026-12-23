package com.coradio.rotation.infrastructure.out.persistense.mapper;

import com.coradio.rotation.domain.model.TrackAudioFeatures;
import com.coradio.rotation.domain.model.TrackInfo;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

@Component
public class TrackInfoMapper implements RowMapper<TrackInfo> {

    @Override
    public TrackInfo mapRow(ResultSet rs, int rowNum) throws SQLException {
        TrackAudioFeatures audioFeatures = null;

        UUID analysisTrackFileId = rs.getObject("analysis_track_file_id", UUID.class);

        if (analysisTrackFileId != null) {
            audioFeatures = new TrackAudioFeatures(
                    getNullableDouble(rs, "bpm"),
                    getNullableDouble(rs, "bpm_confidence"),
                    rs.getString("key"),
                    rs.getString("scale"),
                    getNullableDouble(rs, "key_strength"),
                    getNullableDouble(rs, "danceability"),
                    getNullableDouble(rs, "integrated_loudness"),
                    getNullableDouble(rs, "loudness_range"),
                    getNullableDouble(rs, "dynamic_complexity"),
                    getNullableDouble(rs, "brightness"),
                    getNullableDouble(rs, "bass_ratio"),
                    getNullableDouble(rs, "onset_rate")
            );
        }

        return new TrackInfo(
                rs.getObject("id", UUID.class),
                rs.getString("artist"),
                rs.getString("title"),
                rs.getString("album"),
                rs.getInt("duration"),
                rs.getString("storage_key"),
                audioFeatures
        );
    }

    private Double getNullableDouble(ResultSet rs, String column)
            throws SQLException {
        double value = rs.getDouble(column);
        return rs.wasNull() ? null : value;
    }

}
