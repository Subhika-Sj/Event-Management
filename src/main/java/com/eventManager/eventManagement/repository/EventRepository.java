package com.eventManager.eventManagement.repository;

import com.eventManager.eventManagement.entity.Event;
import com.eventManager.eventManagement.entity.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.repository.query.Param;


@Repository
public interface EventRepository extends JpaRepository<Event, Long> {
    List<Event> findByOrganiser(User organiser);
    List<Event> findByStatus(Event.EventStatus status);
    List<Event> findByIsFeatured(Boolean isFeatured);
    Page<Event> findByStatus(Event.EventStatus status, Pageable pageable);
    Page<Event> findByIsFeatured(Boolean isFeatured, Pageable pageable);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Event e WHERE e.id = :id")
    Optional<Event> findByIdWithLock(Long id);

    @Query("SELECT e FROM Event e WHERE " +
            "e.status = 'PUBLISHED' AND " +
            "e.isDeleted = false AND " +
            "(:title IS NULL OR LOWER(e.title) LIKE LOWER(CONCAT('%', :title, '%'))) AND " +
            "(:venue IS NULL OR LOWER(e.venue) LIKE LOWER(CONCAT('%', :venue, '%'))) AND " +
            "(:minPrice IS NULL OR e.price >= :minPrice) AND " +
            "(:maxPrice IS NULL OR e.price <= :maxPrice) AND " +
            "(:fromDate IS NULL OR e.eventDate >= :fromDate) AND " +
            "(:toDate IS NULL OR e.eventDate <= :toDate)")
    Page<Event> searchEvents(
            @Param("title") String title,
            @Param("venue") String venue,
            @Param("minPrice") Double minPrice,
            @Param("maxPrice") Double maxPrice,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDate") LocalDateTime toDate,
            Pageable pageable);
}