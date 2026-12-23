package com.coradio.rotation.infrastructure.out.persistense.repository;

import com.coradio.rotation.infrastructure.out.persistense.entity.OutboxEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface OutboxRepository extends JpaRepository<OutboxEntity, Long> {

    List<OutboxEntity> findByPublishedAtIsNullOrderByCreatedAtAsc(
            Pageable pageable
    );

    @Modifying
    @Query("""
            UPDATE OutboxEntity e
            SET e.publishedAt = :publishedAt
            WHERE e.id = :id
              AND e.publishedAt IS NULL
            """)
    int markPublished(
            @Param("id") UUID id,
            @Param("publishedAt") Instant publishedAt
    );
}
