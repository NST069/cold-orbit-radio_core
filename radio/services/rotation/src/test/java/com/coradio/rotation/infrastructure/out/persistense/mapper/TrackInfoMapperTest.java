package com.coradio.rotation.infrastructure.out.persistense.mapper;

import com.coradio.rotation.domain.model.TrackInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrackInfoMapperTest {

    @Mock
    ResultSet rs;

    @Test
    void shouldMapResultSetToTrackInfo_noAnalyzer() throws SQLException {
        UUID id = UUID.randomUUID();

        when(rs.getObject("id", UUID.class)).thenReturn(id);
        when(rs.getString("artist")).thenReturn("Artist");
        when(rs.getString("title")).thenReturn("Title");
        when(rs.getString("album")).thenReturn("Album");
        when(rs.getInt("duration")).thenReturn(180);
        when(rs.getString("storage_key")).thenReturn("storage-key");
        when(rs.getObject("analysis_track_file_id", UUID.class)).thenReturn(null);

        TrackInfoMapper mapper = new TrackInfoMapper();

        TrackInfo result = mapper.mapRow(rs, 1);

        assertEquals(id, result.id());
        assertEquals("Artist", result.artist());
        assertEquals("Title", result.title());
        assertEquals("Album", result.album());
        assertEquals(180, result.duration());
        assertEquals("storage-key", result.storageKey());
    }

    @Test
    void shouldMapResultSetToTrackInfo_Analyzer() throws SQLException {
        UUID id = UUID.randomUUID();
        UUID trackFileId = UUID.randomUUID();

        when(rs.getObject("id", UUID.class)).thenReturn(id);
        when(rs.getString("artist")).thenReturn("Artist");
        when(rs.getString("title")).thenReturn("Title");
        when(rs.getString("album")).thenReturn("Album");
        when(rs.getInt("duration")).thenReturn(180);
        when(rs.getString("storage_key")).thenReturn("storage-key");
        when(rs.getObject("analysis_track_file_id", UUID.class)).thenReturn(trackFileId);
        when(rs.getObject("bpm", Double.class)).thenReturn(180.0);
        when(rs.getObject("bpm_confidence", Double.class)).thenReturn(1.0);
        when(rs.getString("key")).thenReturn("A");
        when(rs.getString("scale")).thenReturn("minor");
        when(rs.getObject("key_strength", Double.class)).thenReturn(1.0);

        TrackInfoMapper mapper = new TrackInfoMapper();

        TrackInfo result = mapper.mapRow(rs, 1);

        assertEquals(id, result.id());
        assertEquals("Artist", result.artist());
        assertEquals("Title", result.title());
        assertEquals("Album", result.album());
        assertEquals(180, result.duration());
        assertEquals("storage-key", result.storageKey());
        assertNotNull(result.audioFeatures());
        assertEquals(180.0, result.audioFeatures().bpm());
        assertEquals(1.0, result.audioFeatures().bpmConfidence());
        assertEquals("A", result.audioFeatures().key());
        assertEquals("minor", result.audioFeatures().scale());
        assertEquals(1.0, result.audioFeatures().keyStrength());
    }

}
