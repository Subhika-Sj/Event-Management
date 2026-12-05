package com.eventManager.eventManagement.service;

import com.eventManager.eventManagement.dto.admin.EventStatsResponse;
import com.eventManager.eventManagement.dto.admin.OrganiserRevenueResponse;
import com.eventManager.eventManagement.entity.Event;
import com.eventManager.eventManagement.entity.Registration;
import com.eventManager.eventManagement.entity.Ticket;
import com.eventManager.eventManagement.entity.User;
import com.eventManager.eventManagement.repository.EventRepository;
import com.eventManager.eventManagement.repository.RegistrationRepository;
import com.eventManager.eventManagement.repository.TicketRepository;
import com.eventManager.eventManagement.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class AdminService {

    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;

    public AdminService(EventRepository eventRepository,
                        RegistrationRepository registrationRepository,
                        TicketRepository ticketRepository,
                        UserRepository userRepository, EmailService emailService) {
        this.eventRepository = eventRepository;
        this.registrationRepository = registrationRepository;
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
        this.emailService = emailService;
    }

    public EventStatsResponse getEventStats(Long eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new RuntimeException("Event not found"));

        Integer confirmed = registrationRepository
                .countByEventAndStatus(event,
                        Registration.RegistrationStatus.CONFIRMED);

        Integer waitlisted = registrationRepository
                .countByEventAndStatus(event,
                        Registration.RegistrationStatus.WAITLISTED);

        Integer cancelled = registrationRepository
                .countByEventAndStatus(event,
                        Registration.RegistrationStatus.CANCELLED);

        Integer checkedIn = (int) ticketRepository.findAll()
                .stream()
                .filter(t -> t.getRegistration().getEvent().getId()
                        .equals(eventId))
                .filter(t -> t.getStatus() == Ticket.TicketStatus.USED)
                .count();

        Integer totalRegistrations = confirmed + waitlisted + cancelled;
        Integer remainingCapacity = event.getMaxCapacity() - confirmed;
        Double totalRevenue = confirmed * event.getPrice();

        String checkInRate = confirmed > 0
                ? String.format("%.1f%%",
                (checkedIn.doubleValue() / confirmed) * 100)
                : "0%";

        return EventStatsResponse.builder()
                .eventId(event.getId())
                .eventTitle(event.getTitle())
                .totalRegistrations(totalRegistrations)
                .confirmedRegistrations(confirmed)
                .waitlistedRegistrations(waitlisted)
                .cancelledRegistrations(cancelled)
                .checkedInCount(checkedIn)
                .remainingCapacity(remainingCapacity)
                .totalRevenue(totalRevenue)
                .checkInRate(checkInRate)
                .build();
    }

    public List<EventStatsResponse> getAllEventsStats() {
        return eventRepository.findAll()
                .stream()
                .map(event -> getEventStats(event.getId()))
                .collect(Collectors.toList());
    }

    public void featureEvent(Long eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new RuntimeException("Event not found"));
        event.setIsFeatured(true);
        eventRepository.save(event);
    }

    public void unfeatureEvent(Long eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new RuntimeException("Event not found"));
        event.setIsFeatured(false);
        eventRepository.save(event);
    }

    public List<OrganiserRevenueResponse> getRevenueByOrganiser() {
        return userRepository.findAll()
                .stream()
                .filter(user -> user.getRole() == User.Role.ORGANISER)
                .map(organiser -> {
                    List<Event> events = eventRepository
                            .findByOrganiser(organiser);

                    Integer totalConfirmed = events.stream()
                            .mapToInt(event -> registrationRepository
                                    .countByEventAndStatus(event,
                                            Registration.RegistrationStatus.CONFIRMED))
                            .sum();

                    Double totalRevenue = events.stream()
                            .mapToDouble(event -> {
                                Integer confirmed = registrationRepository
                                        .countByEventAndStatus(event,
                                                Registration.RegistrationStatus.CONFIRMED);
                                return confirmed * event.getPrice();
                            })
                            .sum();

                    return OrganiserRevenueResponse.builder()
                            .organiserId(organiser.getId())
                            .organiserName(organiser.getName())
                            .organiserEmail(organiser.getEmail())
                            .totalEvents(events.size())
                            .totalConfirmedRegistrations(totalConfirmed)
                            .totalRevenue(totalRevenue)
                            .build();
                })
                .collect(Collectors.toList());
    }

    public void bulkCancelEvent(Long eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new RuntimeException("Event not found"));

        event.setStatus(Event.EventStatus.CANCELLED);
        eventRepository.save(event);

        registrationRepository.findAll()
                .stream()
                .filter(r -> r.getEvent().getId().equals(eventId))
                .filter(r -> r.getStatus() !=
                        Registration.RegistrationStatus.CANCELLED)
                .forEach(registration -> {
                    registration.setStatus(
                            Registration.RegistrationStatus.CANCELLED);
                    registrationRepository.save(registration);

                    ticketRepository.findByRegistration(registration)
                            .ifPresent(ticket -> {
                                ticket.setStatus(Ticket.TicketStatus.CANCELLED);
                                ticketRepository.save(ticket);
                            });

                    // Notify every attendee
                    emailService.sendCancellationEmail(
                            registration.getUser().getEmail(),
                            event.getTitle()
                    );
                });
    }
}