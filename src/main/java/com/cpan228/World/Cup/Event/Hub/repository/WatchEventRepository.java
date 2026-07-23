package com.cpan228.World.Cup.Event.Hub.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.cpan228.World.Cup.Event.Hub.model.WatchEvent;

@Repository
public interface WatchEventRepository extends JpaRepository<WatchEvent, Long> {

    Page<WatchEvent> findByTitleContainingIgnoreCase(
            String title,
            Pageable pageable
    );

    Page<WatchEvent> findByCapacityGreaterThan(
            int capacity,
            Pageable pageable
    );

    @Query("SELECT e FROM WatchEvent e ORDER BY e.capacity DESC")
    Page<WatchEvent> findLargestEvents(Pageable pageable);

    @Query("""
            SELECT e
            FROM WatchEvent e
            WHERE e.venue LIKE %?1%
            AND e.capacity >= ?2
            ORDER BY e.eventTime ASC
            """)
    Page<WatchEvent> findEventsByVenueAndCapacity(
            String venue,
            int minCapacity,
            Pageable pageable
    );
}
