package com.coradio.rotation.infrastructure.out.persistense.entity;

import com.coradio.rotation.domain.model.strategy.DjStrategyFilters;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import jakarta.persistence.Column;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "dj_strategy")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DjStrategyEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "description", nullable = false)
    private String description;

    @Column(name = "mood")
    private String mood;

    @Column(name = "valid_for_tracks", nullable = false)
    private Integer validForTracks;

    @Column(name = "tracks_remaining", nullable = false)
    private Integer tracksRemaining;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "filters", nullable = false, columnDefinition = "jsonb")
    private DjStrategyFilters filters;

    @Column(name = "started_at")
    private Instant startedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
