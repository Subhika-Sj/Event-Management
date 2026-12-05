package com.eventManager.eventManagement.repository;

import com.eventManager.eventManagement.entity.Registration;
import com.eventManager.eventManagement.entity.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, Long> {
    Optional<Ticket> findByToken(String token);
    Optional<Ticket> findByRegistration(Registration registration);
    List<Ticket> findByRegistration_User_Email(String email);
}