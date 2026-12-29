package com.eventzone.service;

import com.eventzone.constants.BookingStatus;
import com.eventzone.constants.UserRole;
import com.eventzone.dto.AdminEventResponse;
import com.eventzone.dto.AdminStatsResponse;
import com.eventzone.dto.AdminUserResponse;
import com.eventzone.dto.TicketCategoryResponse;
import com.eventzone.entity.Event;
import com.eventzone.entity.TicketCategory;
import com.eventzone.entity.User;
import com.eventzone.error.ApiException;
import com.eventzone.mapper.TicketCategoryMapper;
import com.eventzone.repository.BookingRepository;
import com.eventzone.repository.EventCategoryRepository;
import com.eventzone.repository.EventRepository;
import com.eventzone.repository.TicketCategoryRepository;
import com.eventzone.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Admin panel: dashboard numbers, every event (activate / deactivate) and user management. */
@Service
@Transactional
public class AdminService {

    private final EventRepository eventRepository;
    private final EventCategoryRepository categoryRepository;
    private final TicketCategoryRepository ticketCategoryRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final TicketCategoryMapper ticketCategoryMapper;

    public AdminService(EventRepository eventRepository, EventCategoryRepository categoryRepository,
            TicketCategoryRepository ticketCategoryRepository, BookingRepository bookingRepository,
            UserRepository userRepository, TicketCategoryMapper ticketCategoryMapper) {
        this.eventRepository = eventRepository;
        this.categoryRepository = categoryRepository;
        this.ticketCategoryRepository = ticketCategoryRepository;
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
        this.ticketCategoryMapper = ticketCategoryMapper;
    }

    // ---------- Dashboard ----------

    @Transactional(readOnly = true)
    public AdminStatsResponse getStats() {
        return new AdminStatsResponse(eventRepository.count(), eventRepository.countByActiveTrue(),
                categoryRepository.count(), bookingRepository.countByStatus(BookingStatus.CONFIRMED),
                userRepository.count());
    }

    // ---------- Events ----------

    /** Every event, active or not, soonest first, with ticket categories and booking totals. */
    @Transactional(readOnly = true)
    public List<AdminEventResponse> listAllEvents() {
        List<Event> events = eventRepository.findAllForAdmin();
        if (events.isEmpty()) {
            return List.of();
        }
        List<TicketCategory> tickets = ticketCategoryRepository
                .findByEventIdInOrderByPriceAsc(events.stream().map(Event::getId).toList());
        Map<UUID, UUID> eventOfTicket = tickets.stream()
                .collect(Collectors.toMap(TicketCategory::getId, t -> t.getEvent().getId()));
        Map<UUID, List<TicketCategoryResponse>> ticketsByEvent = ticketCategoryMapper.toResponses(tickets).stream()
                .collect(Collectors.groupingBy(t -> eventOfTicket.get(t.id())));
        return events.stream()
                .map(e -> toResponse(e, ticketsByEvent.getOrDefault(e.getId(), List.of())))
                .toList();
    }

    /** Hide (false) or show (true) an event in the public catalog. */
    public void setEventActive(UUID eventId, boolean active) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Event was not found."));
        event.setActive(active);
    }

    // ---------- Users ----------

    @Transactional(readOnly = true)
    public List<AdminUserResponse> listUsers() {
        return userRepository.findAll(Sort.by("name")).stream().map(AdminUserResponse::from).toList();
    }

    /** Makes an attendee an organiser. The new role is in their token from their next login. */
    public void promoteToOrganiser(UUID userId) {
        User user = getUser(userId);
        if (user.getRole() != UserRole.ATTENDEE) {
            throw new ApiException(HttpStatus.CONFLICT, "CANNOT_PROMOTE",
                    "Only attendees can be promoted to organiser.");
        }
        user.promoteToOrganiser();
    }

    /** Blocks (false) or allows (true) login. Admin accounts cannot be deactivated. */
    public void setUserActive(UUID userId, boolean active) {
        User user = getUser(userId);
        if (!active && user.getRole() == UserRole.ADMIN) {
            throw new ApiException(HttpStatus.CONFLICT, "CANNOT_DEACTIVATE_ADMIN",
                    "Admin accounts cannot be deactivated.");
        }
        user.setActive(active);
    }

    private User getUser(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User was not found."));
    }

    private static AdminEventResponse toResponse(Event e, List<TicketCategoryResponse> tickets) {
        return new AdminEventResponse(e.getId(), e.getTitle(), e.getDescription(), e.getEventDate(), e.getVenue(),
                e.getCoverImageUrl(), e.getCategory().getId(), e.getCategory().getName(), e.isActive(),
                e.getCreatedAt(), tickets, e.getOrganiser().getName());
    }
}
