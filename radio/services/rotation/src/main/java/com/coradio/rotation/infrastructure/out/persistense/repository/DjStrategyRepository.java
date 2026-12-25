package com.coradio.rotation.infrastructure.out.persistense.repository;

import com.coradio.rotation.infrastructure.out.persistense.entity.DjStrategyEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface DjStrategyRepository
        extends JpaRepository<DjStrategyEntity, UUID> {

    Optional<DjStrategyEntity> findFirstByOrderByCreatedAtDesc();

    @Modifying
    @Transactional
    @Query("""
            UPDATE DjStrategyEntity s
            SET s.tracksRemaining = s.tracksRemaining - :count
            WHERE s.id = :strategyId
              AND s.tracksRemaining >= :count
            """)
    int consumeTracks(
            @Param("strategyId") UUID strategyId,
            @Param("count") int count
    );

    @Modifying
    @Transactional
    @Query("""
            UPDATE DjStrategyEntity s
            SET s.startedAt = :startedAt
            WHERE s.id = :strategyId
              AND s.startedAt IS NULL
            """)
    int markStarted(
            @Param("strategyId") UUID strategyId,
            @Param("startedAt") Instant startedAt
    );
}
