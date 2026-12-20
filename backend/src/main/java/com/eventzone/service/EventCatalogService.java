package com.eventzone.service;

import com.eventzone.dto.EventCategoryResponse;
import com.eventzone.dto.EventDetailResponse;
import com.eventzone.dto.EventSummaryResponse;
import com.eventzone.dto.PublicTicketCategoryResponse;
import com.eventzone.entity.Event;
import com.eventzone.entity.TicketCategory;
import com.eventzone.error.ApiException;
import com.eventzone.repository.EventCategoryRepository;
import com.eventzone.repository.EventRepository;
import com.eventzone.repository.TicketCategoryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Read-only public catalog: what anyone, logged in or not, can browse. */
@Service
@Transactional(readOnly = true)
public class EventCatalogService {

    /** Sort values the frontend sends. Anything else (or none) means by date. */
    public static final String SORT_PRICE_LOW = "price-low";
    public static final String SORT_PRICE_HIGH = "price-high";

    private final EventRepository eventRepository;
    private final TicketCategoryRepository ticketCategoryRepository;
    private final EventCategoryRepository categoryRepository;

    public EventCatalogService(EventRepository eventRepository, TicketCategoryRepository ticketCategoryRepository,
            EventCategoryRepository categoryRepository) {
        this.eventRepository = eventRepository;
        this.ticketCategoryRepository = ticketCategoryRepository;
        this.categoryRepository = categoryRepository;
    }

    /** Active, upcoming events, optionally filtered by category and by text in the title or venue. */
    public List<EventSummaryResponse> listEvents(UUID categoryId, String search, String sort) {
        String pattern = search == null || search.isBlank()
                ? null
                : "%" + search.strip().toLowerCase(Locale.ROOT) + "%";
        List<Event> events = eventRepository.findPublicEvents(OffsetDateTime.now(), categoryId, pattern);
        if (events.isEmpty()) {
            return List.of();
        }

        Map<UUID, List<TicketCategory>> tickets = ticketCategoryRepository
                .findByEventIdInOrderByPriceAsc(events.stream().map(Event::getId).toList()).stream()
                .collect(Collectors.groupingBy(t -> t.getEvent().getId()));

        List<EventSummaryResponse> result = events.stream()
                .map(e -> toSummary(e, tickets.getOrDefault(e.getId(), List.of())))
                .toList();

        // Events without tickets have no price; they go last for both price sorts.
        if (SORT_PRICE_LOW.equals(sort)) {
            return result.stream().sorted(Comparator.comparing(EventSummaryResponse::minPrice,
                    Comparator.nullsLast(Comparator.naturalOrder()))).toList();
        }
        if (SORT_PRICE_HIGH.equals(sort)) {
            return result.stream().sorted(Comparator.comparing(EventSummaryResponse::maxPrice,
                    Comparator.nullsLast(Comparator.<BigDecimal>reverseOrder()))).toList();
        }
        return result;
    }

    /** One active event with its ticket options, cheapest first. Hidden or unknown events give 404. */
    public EventDetailResponse getEvent(UUID id) {
        Event event = eventRepository.findPublicById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Event was not found."));
        List<PublicTicketCategoryResponse> tickets = ticketCategoryRepository.findByEventIdOrderByPriceAsc(id).stream()
                .map(t -> new PublicTicketCategoryResponse(t.getId(), t.getName(), t.getPrice(), t.getTotalSeats(),
                        t.getAvailableSeats()))
                .toList();
        return new EventDetailResponse(event.getId(), event.getTitle(), event.getDescription(), event.getEventDate(),
                event.getVenue(), event.getCoverImageUrl(), event.getCategory().getId(), event.getCategory().getName(),
                event.getOrganiser().getName(), tickets);
    }

    /** All categories by name, each with the number of events (any status) that use it. */
    public List<EventCategoryResponse> listCategories() {
        Map<UUID, Long> counts = eventRepository.countPerCategory().stream()
                .collect(Collectors.toMap(row -> (UUID) row[0], row -> (Long) row[1]));
        return categoryRepository.findAll().stream()
                .sorted(Comparator.comparing(c -> c.getName().toLowerCase(Locale.ROOT)))
                .map(c -> new EventCategoryResponse(c.getId(), c.getName(), counts.getOrDefault(c.getId(), 0L)))
                .toList();
    }

    private static EventSummaryResponse toSummary(Event e, List<TicketCategory> tickets) {
        BigDecimal min = tickets.isEmpty() ? null : tickets.get(0).getPrice();
        BigDecimal max = tickets.isEmpty() ? null : tickets.get(tickets.size() - 1).getPrice();
        return new EventSummaryResponse(e.getId(), e.getTitle(), e.getCategory().getId(), e.getCategory().getName(),
                e.getEventDate(), e.getVenue(), e.getCoverImageUrl(), min, max);
    }
}
