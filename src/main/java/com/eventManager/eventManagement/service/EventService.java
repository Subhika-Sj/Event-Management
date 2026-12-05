package com.eventManager.eventManagement.service;
import com.eventManager.eventManagement.dto.event.CreateEventRequest;
import com.eventManager.eventManagement.dto.event.EventResponse;
import com.eventManager.eventManagement.dto.event.EventSearchRequest;
import com.eventManager.eventManagement.dto.event.PagedEventResponse;
import com.eventManager.eventManagement.entity.Event;
import com.eventManager.eventManagement.entity.User;
import com.eventManager.eventManagement.repository.EventRepository;
import com.eventManager.eventManagement.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class EventService {
    private final EventRepository eventRepository;
    private final UserRepository userRepository;

    public EventService(EventRepository eventRepository,
                        UserRepository userRepository) {
        this.eventRepository = eventRepository;
        this.userRepository = userRepository;
    }

    public EventResponse createEvent(CreateEventRequest request) {
        User organiser = getCurrentUser();
        Event event = Event.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .venue(request.getVenue())
                .eventDate(request.getEventDate())
                .maxCapacity(request.getMaxCapacity())
                .price(request.getPrice())
                .organiser(organiser)
                .status(Event.EventStatus.DRAFT)
                .isFeatured(false)
                .build();

        Event saved = eventRepository.save(event);
        return mapToResponse(saved);
    }

    public EventResponse publishEvent(Long eventId) {
        User currentUser = getCurrentUser();
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new RuntimeException("Event not found"));
        if (!event.getOrganiser().getId().equals(currentUser.getId())) {
            throw new RuntimeException("You are not authorized to publish this event");
        }
        if (event.getStatus() != Event.EventStatus.DRAFT) {
            throw new RuntimeException("Only DRAFT events can be published");
        }
        event.setStatus(Event.EventStatus.PUBLISHED);
        Event saved = eventRepository.save(event);
        return mapToResponse(saved);
    }

    public EventResponse cancelEvent(Long eventId) {
        User currentUser = getCurrentUser();
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new RuntimeException("Event not found"));

        if (!event.getOrganiser().getId().equals(currentUser.getId())) {
            throw new RuntimeException("You are not authorized to cancel this event");
        }

        if (event.getStatus() == Event.EventStatus.COMPLETED ||
                event.getStatus() == Event.EventStatus.CANCELLED) {
            throw new RuntimeException("Event is already completed or cancelled");
        }

        event.setStatus(Event.EventStatus.CANCELLED);
        Event saved = eventRepository.save(event);
        return mapToResponse(saved);
    }

    public PagedEventResponse getAllPublishedEvents(int page, int size) {
        Pageable pageable = PageRequest.of(page, size,
                Sort.by("eventDate").ascending());
        Page<Event> eventPage = eventRepository
                .findByStatus(Event.EventStatus.PUBLISHED, pageable);

        List<EventResponse> events = eventPage.getContent()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());

        return PagedEventResponse.builder()
                .events(events)
                .currentPage(eventPage.getNumber())
                .totalPages(eventPage.getTotalPages())
                .totalElements(eventPage.getTotalElements())
                .pageSize(eventPage.getSize())
                .hasNext(eventPage.hasNext())
                .hasPrevious(eventPage.hasPrevious())
                .build();
    }
    public List<EventResponse> getFeaturedEvents() {
        return eventRepository.findByIsFeatured(true)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public PagedEventResponse searchEvents(EventSearchRequest request) {
        Sort sort = request.getSortDir().equalsIgnoreCase("desc")
                ? Sort.by(request.getSortBy()).descending()
                : Sort.by(request.getSortBy()).ascending();
        Pageable pageable = PageRequest.of(
                request.getPage(),
                request.getSize(),
                sort
        );
        Page<Event> eventPage = eventRepository.searchEvents(
                request.getTitle(),
                request.getVenue(),
                request.getMinPrice(),
                request.getMaxPrice(),
                request.getFromDate(),
                request.getToDate(),
                pageable
        );
        List<EventResponse> events = eventPage.getContent()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
        return PagedEventResponse.builder()
                .events(events)
                .currentPage(eventPage.getNumber())
                .totalPages(eventPage.getTotalPages())
                .totalElements(eventPage.getTotalElements())
                .pageSize(eventPage.getSize())
                .hasNext(eventPage.hasNext())
                .hasPrevious(eventPage.hasPrevious())
                .build();
    }

    public List<EventResponse> getMyEvents() {
        User currentUser = getCurrentUser();
        return eventRepository.findByOrganiser(currentUser)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public EventResponse getEventById(Long eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new RuntimeException("Event not found"));
        return mapToResponse(event);
    }

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext()
                .getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    public EventResponse unpublishEvent(Long eventId) {
        User currentUser = getCurrentUser();
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new RuntimeException("Event not found"));
        if (!event.getOrganiser().getId().equals(currentUser.getId())) {
            throw new RuntimeException(
                    "You are not authorized to unpublish this event");
        }
        if (event.getStatus() != Event.EventStatus.PUBLISHED) {
            throw new RuntimeException("Only PUBLISHED events can be unpublished");
        }
        event.setStatus(Event.EventStatus.DRAFT);
        Event saved = eventRepository.save(event);
        return mapToResponse(saved);
    }

    public void softDeleteEvent(Long eventId) {
        User currentUser = getCurrentUser();
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new RuntimeException("Event not found"));

        if (!event.getOrganiser().getId().equals(currentUser.getId())) {
            throw new RuntimeException(
                    "You are not authorized to delete this event");
        }
        event.setIsDeleted(true);
        eventRepository.save(event);
    }

    private EventResponse mapToResponse(Event event) {
        return EventResponse.builder()
                .id(event.getId())
                .title(event.getTitle())
                .description(event.getDescription())
                .venue(event.getVenue())
                .eventDate(event.getEventDate())
                .maxCapacity(event.getMaxCapacity())
                .price(event.getPrice())
                .status(event.getStatus())
                .organiserName(event.getOrganiser().getName())
                .organiserEmail(event.getOrganiser().getEmail())
                .createdAt(event.getCreatedAt())
                .build();
    }
}