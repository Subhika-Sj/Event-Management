package com.eventManager.eventManagement.repository;

import com.eventManager.eventManagement.entity.Event;
import com.eventManager.eventManagement.entity.Registration;
import com.eventManager.eventManagement.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface RegistrationRepository extends JpaRepository<Registration, Long> {
    Optional<Registration> findByUserAndEvent(User user, Event event);
    Boolean existsByUserAndEvent(User user, Event event);
    Integer countByEventAndStatus(Event event, Registration.RegistrationStatus status);

    @Query(value = "SELECT * FROM registrations WHERE event_id = :eventId " +
            "AND status = 'WAITLISTED' ORDER BY registered_at ASC LIMIT 1",
            nativeQuery = true)
    Optional<Registration> findFirstWaitlistedByEvent(Long eventId);
}