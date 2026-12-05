package com.eventManager.eventManagement.service;

import com.eventManager.eventManagement.dto.registration.RegistrationResponse;
import com.eventManager.eventManagement.entity.Event;
import com.eventManager.eventManagement.entity.Registration;
import com.eventManager.eventManagement.entity.Ticket;
import com.eventManager.eventManagement.entity.User;
import com.eventManager.eventManagement.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistrationService {

    private final RegistrationRepository registrationRepository;
    private final EventRepository eventRepository;
    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;
    private static final Logger logger = LoggerFactory
            .getLogger(RegistrationService.class);

    public RegistrationService(RegistrationRepository registrationRepository,
                               EventRepository eventRepository,
                               TicketRepository ticketRepository,
                               UserRepository userRepository, EmailService emailService) {
        this.registrationRepository = registrationRepository;
        this.eventRepository = eventRepository;
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
        this.emailService = emailService;
    }

    @Transactional
    public RegistrationResponse registerForEvent(Long eventId) {
        User currentUser = getCurrentUser();

        Event event = eventRepository.findByIdWithLock(eventId)
                .orElseThrow(() -> new RuntimeException("Event not found"));
        if (event.getStatus() != Event.EventStatus.PUBLISHED) {
            throw new RuntimeException("Event is not open for registration");
        }

        if (registrationRepository.existsByUserAndEvent(currentUser, event)) {
            throw new RuntimeException("You are already registered for this event");
        }

        Integer confirmedCount = registrationRepository
                .countByEventAndStatus(event, Registration.RegistrationStatus.CONFIRMED);

        Registration registration;

        if (confirmedCount < event.getMaxCapacity()) {
            registration = Registration.builder()
                    .user(currentUser)
                    .event(event)
                    .status(Registration.RegistrationStatus.CONFIRMED)
                    .build();
            registrationRepository.save(registration);

            Ticket ticket = Ticket.builder()
                    .registration(registration)
                    .status(Ticket.TicketStatus.CONFIRMED)
                    .build();
            ticketRepository.save(ticket);
            logger.info("User {} registered for event {} with status {}",
                    currentUser.getEmail(),
                    event.getTitle(),
                    registration.getStatus());

            // Send confirmation email
            emailService.sendRegistrationConfirmationEmail(
                    currentUser.getEmail(),
                    event.getTitle()
            );

        } else {
            registration = Registration.builder()
                    .user(currentUser)
                    .event(event)
                    .status(Registration.RegistrationStatus.WAITLISTED)
                    .build();
            registrationRepository.save(registration);

            // Send waitlist email
            emailService.sendWaitlistEmail(
                    currentUser.getEmail(),
                    event.getTitle()
            );
        }

        return mapToResponse(registration);
    }

    @Transactional
    public RegistrationResponse cancelRegistration(Long registrationId) {
        User currentUser = getCurrentUser();

        Registration registration = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new RuntimeException("Registration not found"));

        if (!registration.getUser().getId().equals(currentUser.getId())) {
            throw new RuntimeException("Not authorized to cancel this registration");
        }

        if (registration.getStatus() == Registration.RegistrationStatus.CANCELLED) {
            throw new RuntimeException("Registration already cancelled");
        }

        boolean wasConfirmed = registration.getStatus()
                == Registration.RegistrationStatus.CONFIRMED;

        registration.setStatus(Registration.RegistrationStatus.CANCELLED);
        registrationRepository.save(registration);

        // Send cancellation email
        emailService.sendCancellationEmail(
                currentUser.getEmail(),
                registration.getEvent().getTitle()
        );

        // Cancel ticket if exists
        ticketRepository.findByRegistration(registration)
                .ifPresent(ticket -> {
                    ticket.setStatus(Ticket.TicketStatus.CANCELLED);
                    ticketRepository.save(ticket);
                });

        // Promote waitlisted user if seat freed
        if (wasConfirmed) {
            promoteWaitlistedUser(registration.getEvent());
        }

        return mapToResponse(registration);
    }

    private void promoteWaitlistedUser(Event event) {
        registrationRepository.findFirstWaitlistedByEvent(event.getId())
                .ifPresent(waitlisted -> {
                    waitlisted.setStatus(Registration.RegistrationStatus.CONFIRMED);
                    registrationRepository.save(waitlisted);

                    // Generate ticket for promoted user
                    Ticket ticket = Ticket.builder()
                            .registration(waitlisted)
                            .status(Ticket.TicketStatus.CONFIRMED)
                            .build();
                    ticketRepository.save(ticket);
                    logger.info("User {} promoted from waitlist for event {}",
                            waitlisted.getUser().getEmail(),
                            waitlisted.getEvent().getTitle());
                    // Send promotion email
                    emailService.sendWaitlistPromotionEmail(
                            waitlisted.getUser().getEmail(),
                            waitlisted.getEvent().getTitle()
                    );
                });

    }

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext()
                .getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    private RegistrationResponse mapToResponse(Registration registration) {
        return RegistrationResponse.builder()
                .id(registration.getId())
                .eventTitle(registration.getEvent().getTitle())
                .userName(registration.getUser().getName())
                .userEmail(registration.getUser().getEmail())
                .status(registration.getStatus())
                .registeredAt(registration.getRegisteredAt())
                .build();
    }
}