package com.eventzone.service;

import com.eventzone.constants.UserRole;
import com.eventzone.dto.EventRequest;
import com.eventzone.dto.OrganiserEventResponse;
import com.eventzone.dto.TicketCategoryResponse;
import com.eventzone.entity.Event;
import com.eventzone.entity.EventCategory;
import com.eventzone.entity.TicketCategory;
import com.eventzone.entity.User;
import com.eventzone.exception.BadRequestException;
import com.eventzone.exception.ConflictException;
import com.eventzone.exception.ForbiddenException;
import com.eventzone.exception.ResourceNotFoundException;
import com.eventzone.mapper.TicketCategoryMapper;
import com.eventzone.repository.BookingRepository;
import com.eventzone.repository.EventCategoryRepository;
import com.eventzone.repository.EventRepository;
import com.eventzone.repository.TicketCategoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Organiser dashboard: create, edit, delete and list the organiser's own events. */
@Service
public class OrganiserEventService {

    private final EventRepository eventRepository;
    private final EventCategoryRepository categoryRepository;
    private final TicketCategoryRepository ticketCategoryRepository;
    private final BookingRepository bookingRepository;
    private final TicketCategoryMapper ticketCategoryMapper;

    public OrganiserEventService(EventRepository eventRepository,
                                 EventCategoryRepository categoryRepository,
                                 TicketCategoryRepository ticketCategoryRepository,
                                 BookingRepository bookingRepository,
                                 TicketCategoryMapper ticketCategoryMapper) {
        this.eventRepository = eventRepository;
        this.categoryRepository = categoryRepository;
        this.ticketCategoryRepository = ticketCategoryRepository;
        this.bookingRepository = bookingRepository;
        this.ticketCategoryMapper = ticketCategoryMapper;
    }

    @Transactional(readOnly = true)
    public List<OrganiserEventResponse> listMyEvents(User organiser) {
        List<Event> events = eventRepository.findByOrganiserWithCategory(organiser.getId());
        if (events.isEmpty()) {
            return List.of();
        }
        List<UUID> eventIds = events.stream().map(Event::getId).toList();
        List<TicketCategory> categories = ticketCategoryRepository.findByEventIdInOrderByPriceAsc(eventIds);
        Map<UUID, TicketCategoryResponse> responses = ticketCategoryMapper.toResponses(categories).stream()
                .collect(Collectors.toMap(TicketCategoryResponse::id, r -> r));
        Map<UUID, List<TicketCategoryResponse>> byEvent = categories.stream()
                .collect(Collectors.groupingBy(c -> c.getEvent().getId(),
                        Collectors.mapping(c -> responses.get(c.getId()), Collectors.toList())));
        return events.stream()
                .map(e -> toResponse(e, byEvent.getOrDefault(e.getId(), List.of())))
                .toList();
    }

    @Transactional(readOnly = true)
    public OrganiserEventResponse getMyEvent(UUID eventId, User user) {
        Event event = findEditableEvent(eventId, user);
        return toResponse(event, ticketCategoryMapper.toResponses(
                ticketCategoryRepository.findByEventIdOrderByPriceAsc(eventId)));
    }

    @Transactional
    public OrganiserEventResponse create(EventRequest request, User organiser) {
        Event event = new Event();
        event.setOrganiser(organiser);
        apply(event, request);
        return toResponse(eventRepository.saveAndFlush(event), List.of());
    }

    @Transactional
    public OrganiserEventResponse update(UUID eventId, EventRequest request, User user) {
        Event event = findEditableEvent(eventId, user);
        apply(event, request);
        return toResponse(event, ticketCategoryMapper.toResponses(
                ticketCategoryRepository.findByEventIdOrderByPriceAsc(eventId)));
    }

    /**
     * Deletes the event and its ticket categories. Not allowed once anyone has booked it, because the
     * bookings must be kept; ask an admin to deactivate the event instead.
     */
    @Transactional
    public void delete(UUID eventId, User user) {
        Event event = findEditableEvent(eventId, user);
        if (bookingRepository.existsByTicketCategoryEventId(eventId)) {
            throw new ConflictException("This event already has bookings and cannot be deleted");
        }
        ticketCategoryRepository.deleteAll(ticketCategoryRepository.findByEventIdOrderByPriceAsc(eventId));
        eventRepository.delete(event);
    }

    /** The event if the user is its organiser or an admin; 404 / 403 otherwise. */
    Event findEditableEvent(UUID eventId, User user) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        if (!event.isOwnedBy(user) && !user.getRole().equals(UserRole.ADMIN)) {
            throw new ForbiddenException("You can only manage your own events");
        }
        return event;
    }

    private void apply(Event event, EventRequest request) {
        EventCategory category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new BadRequestException("Event category not found"));
        event.setCategory(category);
        event.setTitle(request.title().trim());
        event.setDescription(request.description().trim());
        event.setEventDate(request.eventDate());
        event.setVenue(request.venue().trim());
        String url = request.coverImageUrl();
        event.setCoverImageUrl(url == null || url.isBlank() ? null : url.trim());
    }

    private OrganiserEventResponse toResponse(Event e, List<TicketCategoryResponse> ticketCategories) {
        return new OrganiserEventResponse(e.getId(), e.getTitle(), e.getDescription(), e.getEventDate(),
                e.getVenue(), e.getCoverImageUrl(), e.getCategory().getId(), e.getCategory().getName(),
                e.isActive(), e.getCreatedAt(), ticketCategories);
    }
}
