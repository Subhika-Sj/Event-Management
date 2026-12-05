package com.eventManager.eventManagement.controller;

import com.eventManager.eventManagement.dto.admin.EventStatsResponse;
import com.eventManager.eventManagement.dto.admin.OrganiserRevenueResponse;
import com.eventManager.eventManagement.service.AdminService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/events/{eventId}/stats")
    public ResponseEntity<EventStatsResponse> getEventStats(
            @PathVariable Long eventId) {
        return ResponseEntity.ok(adminService.getEventStats(eventId));
    }

    @GetMapping("/events/stats")
    public ResponseEntity<List<EventStatsResponse>> getAllEventsStats() {
        return ResponseEntity.ok(adminService.getAllEventsStats());
    }

    @DeleteMapping("/events/{eventId}/cancel")
    public ResponseEntity<String> bulkCancelEvent(
            @PathVariable Long eventId) {
        adminService.bulkCancelEvent(eventId);
        return ResponseEntity.ok("Event cancelled and all registrations notified.");
    }

    @PatchMapping("/events/{eventId}/feature")
    public ResponseEntity<String> featureEvent(
            @PathVariable Long eventId) {
        adminService.featureEvent(eventId);
        return ResponseEntity.ok("Event featured successfully.");
    }

    @PatchMapping("/events/{eventId}/unfeature")
    public ResponseEntity<String> unfeatureEvent(
            @PathVariable Long eventId) {
        adminService.unfeatureEvent(eventId);
        return ResponseEntity.ok("Event unfeatured successfully.");
    }

    @GetMapping("/organisers/revenue")
    public ResponseEntity<List<OrganiserRevenueResponse>> getRevenueByOrganiser() {
        return ResponseEntity.ok(adminService.getRevenueByOrganiser());
    }
}