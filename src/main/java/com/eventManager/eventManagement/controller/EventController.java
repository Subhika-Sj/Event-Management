package com.eventManager.eventManagement.controller;

import com.eventManager.eventManagement.dto.event.CreateEventRequest;
import com.eventManager.eventManagement.dto.event.EventResponse;
import com.eventManager.eventManagement.dto.event.EventSearchRequest;
import com.eventManager.eventManagement.dto.event.PagedEventResponse;
import com.eventManager.eventManagement.service.EventService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @PostMapping("/create-event")
    @PreAuthorize("hasRole('ORGANISER')")
    public ResponseEntity<EventResponse> createEvent(
            @Valid @RequestBody CreateEventRequest request) {
        return ResponseEntity.ok(eventService.createEvent(request));
    }

    @PatchMapping("/{eventId}/publish")
    @PreAuthorize("hasRole('ORGANISER')")
    public ResponseEntity<EventResponse> publishEvent(
            @PathVariable Long eventId) {
        return ResponseEntity.ok(eventService.publishEvent(eventId));
    }

    @PatchMapping("/{eventId}/cancel")
    @PreAuthorize("hasRole('ORGANISER')")
    public ResponseEntity<EventResponse> cancelEvent(
            @PathVariable Long eventId) {
        return ResponseEntity.ok(eventService.cancelEvent(eventId));
    }

    @GetMapping("/fetch-published-events")
    public ResponseEntity<PagedEventResponse> getAllPublishedEvents(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(
                eventService.getAllPublishedEvents(page, size));
    }

    @GetMapping("/my-events")
    @PreAuthorize("hasRole('ORGANISER')")
    public ResponseEntity<List<EventResponse>> getMyEvents() {
        return ResponseEntity.ok(eventService.getMyEvents());
    }

    @GetMapping("/fetchEventById/{eventId}")
    public ResponseEntity<EventResponse> getEventById(
            @PathVariable Long eventId) {
        return ResponseEntity.ok(eventService.getEventById(eventId));
    }

    @GetMapping("/search")
    public ResponseEntity<PagedEventResponse> searchEvents(
            EventSearchRequest request) {
        return ResponseEntity.ok(eventService.searchEvents(request));
    }

    @GetMapping("/featured")
    public ResponseEntity<List<EventResponse>> getFeaturedEvents() {
        return ResponseEntity.ok(eventService.getFeaturedEvents());
    }

    @PatchMapping("/{eventId}/unpublish")
    @PreAuthorize("hasRole('ORGANISER')")
    public ResponseEntity<EventResponse> unpublishEvent(
            @PathVariable Long eventId) {
        return ResponseEntity.ok(eventService.unpublishEvent(eventId));
    }

    @DeleteMapping("/{eventId}")
    @PreAuthorize("hasRole('ORGANISER')")
    public ResponseEntity<String> softDeleteEvent(
            @PathVariable Long eventId) {
        eventService.softDeleteEvent(eventId);
        return ResponseEntity.ok("Event deleted successfully.");
    }
}