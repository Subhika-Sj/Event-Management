package com.eventManager.eventManagement.controller;

import com.eventManager.eventManagement.dto.ticket.TicketResponse;
import com.eventManager.eventManagement.service.TicketService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @GetMapping("/{token}")
    @PreAuthorize("hasRole('ATTENDEE')")
    public ResponseEntity<TicketResponse> getMyTicket(
            @PathVariable String token) {
        return ResponseEntity.ok(ticketService.getMyTicket(token));
    }

    @PostMapping("/{token}/checkin")
    @PreAuthorize("hasRole('ORGANISER')")
    public ResponseEntity<TicketResponse> checkIn(
            @PathVariable String token) {
        return ResponseEntity.ok(ticketService.checkIn(token));
    }

    @GetMapping("/my-tickets")
    @PreAuthorize("hasRole('ATTENDEE')")
    public ResponseEntity<List<TicketResponse>> getMyTickets() {
        return ResponseEntity.ok(ticketService.getMyTickets());
    }
}