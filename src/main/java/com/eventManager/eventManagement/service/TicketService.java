package com.eventManager.eventManagement.service;
import com.eventManager.eventManagement.dto.ticket.TicketResponse;
import com.eventManager.eventManagement.entity.Ticket;
import com.eventManager.eventManagement.entity.User;
import com.eventManager.eventManagement.repository.TicketRepository;
import com.eventManager.eventManagement.repository.UserRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class TicketService {

    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;

    public TicketService(TicketRepository ticketRepository,
                         UserRepository userRepository) {
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
    }

    // Attendee views their ticket
    public TicketResponse getMyTicket(String token) {
        Ticket ticket = ticketRepository.findByToken(token)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));

        User currentUser = getCurrentUser();
        if (!ticket.getRegistration().getUser().getId()
                .equals(currentUser.getId())) {
            throw new RuntimeException("Not authorized to view this ticket");
        }

        return mapToResponse(ticket);
    }

    // Organiser checks in attendee — idempotent
    @Transactional
    public TicketResponse checkIn(String token) {
        Ticket ticket = ticketRepository.findByToken(token)
                .orElseThrow(() -> new RuntimeException("Ticket not found"));

        // Idempotent — if already USED return 200 not error
        if (ticket.getStatus() == Ticket.TicketStatus.USED) {
            return mapToResponse(ticket);
        }

        if (ticket.getStatus() == Ticket.TicketStatus.CANCELLED) {
            throw new RuntimeException("Ticket is cancelled");
        }

        ticket.setStatus(Ticket.TicketStatus.USED);
        ticketRepository.save(ticket);

        return mapToResponse(ticket);
    }

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext()
                .getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    public List<TicketResponse> getMyTickets() {
        String email = SecurityContextHolder.getContext()
                .getAuthentication().getName();
        return ticketRepository.findByRegistration_User_Email(email)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private TicketResponse mapToResponse(Ticket ticket) {
        return TicketResponse.builder()
                .id(ticket.getId())
                .token(ticket.getToken())
                .eventTitle(ticket.getRegistration().getEvent().getTitle())
                .userName(ticket.getRegistration().getUser().getName())
                .userEmail(ticket.getRegistration().getUser().getEmail())
                .status(ticket.getStatus())
                .issuedAt(ticket.getIssuedAt())
                .build();
    }
}