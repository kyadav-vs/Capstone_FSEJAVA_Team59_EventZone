package com.eventzone.service;

import com.eventzone.constants.UserRole;
import com.eventzone.dto.EventCategoryResponse;
import com.eventzone.dto.EventDetailResponse;
import com.eventzone.dto.EventSummaryResponse;
import com.eventzone.dto.PublicTicketCategoryResponse;
import com.eventzone.entity.Event;
import com.eventzone.entity.EventCategory;
import com.eventzone.entity.TicketCategory;
import com.eventzone.entity.User;
import com.eventzone.error.ApiException;
import com.eventzone.repository.EventCategoryRepository;
import com.eventzone.repository.EventRepository;
import com.eventzone.repository.TicketCategoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventCatalogServiceTest {

    @Mock private EventRepository eventRepository;
    @Mock private TicketCategoryRepository ticketCategoryRepository;
    @Mock private EventCategoryRepository categoryRepository;

    private EventCatalogService service;
    private EventCategory concert;
    private User organiser;

    @BeforeEach
    void setUp() {
        service = new EventCatalogService(eventRepository, ticketCategoryRepository, categoryRepository);
        concert = category("Concert");
        organiser = new User("org@test.com", "hash", "Olivia Organiser", UserRole.ORGANISER);
    }

    private static EventCategory category(String name) {
        EventCategory c = new EventCategory();
        c.setId(UUID.randomUUID());
        c.setName(name);
        return c;
    }

    private Event event(String title) {
        Event e = new Event();
        e.setId(UUID.randomUUID());
        e.setTitle(title);
        e.setDescription(title + " description");
        e.setCategory(concert);
        e.setOrganiser(organiser);
        e.setVenue("Venue of " + title);
        e.setEventDate(OffsetDateTime.now().plusDays(5));
        e.setCoverImageUrl("https://img.test/" + title + ".png");
        return e;
    }

    private static TicketCategory ticket(Event event, String name, String price) {
        TicketCategory t = new TicketCategory();
        t.setId(UUID.randomUUID());
        t.setEvent(event);
        t.setName(name);
        t.setPrice(new BigDecimal(price));
        t.setTotalSeats(100);
        t.setAvailableSeats(40);
        return t;
    }

    // ---------- listEvents ----------

    @Test
    void listEventsWithoutSearchPassesNullPatternAndReturnsEmptyWhenNoEvents() {
        when(eventRepository.findPublicEvents(any(), isNull(), isNull())).thenReturn(List.of());

        assertThat(service.listEvents(null, null, null)).isEmpty();
        verifyNoInteractions(ticketCategoryRepository);
    }

    @Test
    void listEventsTreatsBlankSearchAsNoSearch() {
        UUID categoryId = UUID.randomUUID();
        when(eventRepository.findPublicEvents(any(), eq(categoryId), isNull())).thenReturn(List.of());

        assertThat(service.listEvents(categoryId, "   ", null)).isEmpty();
    }

    @Test
    void listEventsBuildsLowercaseTrimmedLikePattern() {
        when(eventRepository.findPublicEvents(any(), isNull(), eq("%rock night%"))).thenReturn(List.of());

        service.listEvents(null, "  Rock NIGHT ", null);

        verify(eventRepository).findPublicEvents(any(), isNull(), eq("%rock night%"));
    }

    @Test
    void listEventsKeepsRepositoryOrderAndComputesMinAndMaxPrice() {
        Event rock = event("Rock");
        Event jazz = event("Jazz");
        when(eventRepository.findPublicEvents(any(), isNull(), isNull())).thenReturn(List.of(rock, jazz));
        // Repository returns tickets cheapest first
        when(ticketCategoryRepository.findByEventIdInOrderByPriceAsc(List.of(rock.getId(), jazz.getId())))
                .thenReturn(List.of(ticket(rock, "General", "500"), ticket(rock, "VIP", "2000")));

        List<EventSummaryResponse> result = service.listEvents(null, null, "unknown-sort");

        assertThat(result).extracting(EventSummaryResponse::title).containsExactly("Rock", "Jazz");
        EventSummaryResponse first = result.get(0);
        assertThat(first.id()).isEqualTo(rock.getId());
        assertThat(first.categoryId()).isEqualTo(concert.getId());
        assertThat(first.categoryName()).isEqualTo("Concert");
        assertThat(first.venue()).isEqualTo("Venue of Rock");
        assertThat(first.eventDate()).isEqualTo(rock.getEventDate());
        assertThat(first.coverImageUrl()).isEqualTo("https://img.test/Rock.png");
        assertThat(first.minPrice()).isEqualByComparingTo("500");
        assertThat(first.maxPrice()).isEqualByComparingTo("2000");
        // An event without tickets has no price
        assertThat(result.get(1).minPrice()).isNull();
        assertThat(result.get(1).maxPrice()).isNull();
    }

    @Test
    void listEventsSortsByLowestPriceWithUnpricedEventsLast() {
        Event cheap = event("Cheap");
        Event pricey = event("Pricey");
        Event free = event("NoTickets");
        when(eventRepository.findPublicEvents(any(), isNull(), isNull())).thenReturn(List.of(free, pricey, cheap));
        when(ticketCategoryRepository.findByEventIdInOrderByPriceAsc(anyList()))
                .thenReturn(List.of(ticket(cheap, "G", "100"), ticket(pricey, "G", "900")));

        List<EventSummaryResponse> result = service.listEvents(null, null, EventCatalogService.SORT_PRICE_LOW);

        assertThat(result).extracting(EventSummaryResponse::title).containsExactly("Cheap", "Pricey", "NoTickets");
    }

    @Test
    void listEventsSortsByHighestPriceWithUnpricedEventsLast() {
        Event cheap = event("Cheap");
        Event pricey = event("Pricey");
        Event free = event("NoTickets");
        when(eventRepository.findPublicEvents(any(), isNull(), isNull())).thenReturn(List.of(free, cheap, pricey));
        when(ticketCategoryRepository.findByEventIdInOrderByPriceAsc(anyList()))
                .thenReturn(List.of(ticket(cheap, "G", "100"), ticket(pricey, "G", "900")));

        List<EventSummaryResponse> result = service.listEvents(null, null, EventCatalogService.SORT_PRICE_HIGH);

        assertThat(result).extracting(EventSummaryResponse::title).containsExactly("Pricey", "Cheap", "NoTickets");
    }

    // ---------- getEvent ----------

    @Test
    void getEventReturnsDetailWithTicketsCheapestFirst() {
        Event rock = event("Rock");
        TicketCategory general = ticket(rock, "General", "500");
        TicketCategory vip = ticket(rock, "VIP", "2000");
        when(eventRepository.findPublicById(rock.getId())).thenReturn(Optional.of(rock));
        when(ticketCategoryRepository.findByEventIdOrderByPriceAsc(rock.getId())).thenReturn(List.of(general, vip));

        EventDetailResponse detail = service.getEvent(rock.getId());

        assertThat(detail.id()).isEqualTo(rock.getId());
        assertThat(detail.title()).isEqualTo("Rock");
        assertThat(detail.description()).isEqualTo("Rock description");
        assertThat(detail.categoryName()).isEqualTo("Concert");
        assertThat(detail.organiserName()).isEqualTo("Olivia Organiser");
        assertThat(detail.ticketCategories()).containsExactly(
                new PublicTicketCategoryResponse(general.getId(), "General", new BigDecimal("500"), 100, 40),
                new PublicTicketCategoryResponse(vip.getId(), "VIP", new BigDecimal("2000"), 100, 40));
    }

    @Test
    void getEventOfHiddenOrUnknownEventIsNotFound() {
        UUID id = UUID.randomUUID();
        when(eventRepository.findPublicById(id)).thenReturn(Optional.empty());

        Throwable thrown = catchThrowable(() -> service.getEvent(id));

        assertThat(thrown).isInstanceOfSatisfying(ApiException.class, ex -> {
            assertThat(ex.status()).isEqualTo(HttpStatus.NOT_FOUND);
            assertThat(ex.code()).isEqualTo("EVENT_NOT_FOUND");
        });
        verifyNoInteractions(ticketCategoryRepository);
    }

    // ---------- listCategories ----------

    @Test
    void listCategoriesSortsByNameIgnoringCaseAndAddsEventCounts() {
        EventCategory sports = category("sports");
        EventCategory workshop = category("Workshop");
        when(eventRepository.countPerCategory())
                .thenReturn(List.<Object[]>of(new Object[] { concert.getId(), 3L }, new Object[] { sports.getId(), 1L }));
        when(categoryRepository.findAll()).thenReturn(List.of(workshop, sports, concert));

        List<EventCategoryResponse> result = service.listCategories();

        assertThat(result).containsExactly(
                new EventCategoryResponse(concert.getId(), "Concert", 3L),
                new EventCategoryResponse(sports.getId(), "sports", 1L),
                new EventCategoryResponse(workshop.getId(), "Workshop", 0L));
    }
}
