package com.mohammad.booking_service.repository;

import com.mohammad.booking_service.entity.OutboxEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;

@Repository
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {
    @Query("SELECT e " +
            "FROM OutboxEvent e " +
            "WHERE e.status = 'PENDING' " +
            "AND e.nextAttemptAt <= :now " +
            "ORDER BY e.createdAt ASC")
    Page<OutboxEvent> findPendingEventsReadyToPublish(LocalDateTime now, Pageable pageable);

    @Query("DELETE FROM OutboxEvent e " +
            "WHERE e.status = 'PUBLISHED' " +
            "AND e.publishedAt < :cutoff")
    void deleteOldPublishedEvents(LocalDateTime cutoff);
}
