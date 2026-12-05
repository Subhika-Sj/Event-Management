package com.eventManager.eventManagement.controller;

import com.eventManager.eventManagement.dto.registration.RegistrationResponse;
import com.eventManager.eventManagement.service.RegistrationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/registrations")
public class RegistrationController {

    private final RegistrationService registrationService;

    public RegistrationController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @PostMapping("/events/{eventId}")
    @PreAuthorize("hasRole('ATTENDEE')")
    public ResponseEntity<RegistrationResponse> registerForEvent(
            @PathVariable Long eventId) {
        return ResponseEntity.ok(
                registrationService.registerForEvent(eventId));
    }

    @DeleteMapping("/{registrationId}")
    @PreAuthorize("hasRole('ATTENDEE')")
    public ResponseEntity<RegistrationResponse> cancelRegistration(
            @PathVariable Long registrationId) {
        return ResponseEntity.ok(
                registrationService.cancelRegistration(registrationId));
    }
}