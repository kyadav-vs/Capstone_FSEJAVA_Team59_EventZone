package com.eventzone.service;

import com.eventzone.dto.EventRequest;
import com.eventzone.dto.OrganiserEventResponse;
import com.eventzone.dto.TicketCategoryResponse;
import com.eventzone.entity.Event;
import com.eventzone.entity.EventCategory;
import com.eventzone.constants.UserRole;
import org.springframework.test.util.ReflectionTestUtils;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrganiserEventServiceTest {

    @Mock private EventRepository eventRepository;
    @Mock private EventCategoryRepository categoryRepository;
    @Mock private TicketCategoryRepository ticketCategoryRepository;
    @Mock private BookingRepository bookingRepository;
    @Mock private TicketCategoryMapper mapper;
    @InjectMocks private OrganiserEventService service;

    private User organiser;
    private User otherOrganiser;
    private User admin;
    private EventCategory concert;

    @BeforeEach
    void setUp() {
        organiser = user(UserRole.ORGANISER);
        otherOrganiser = user(UserRole.ORGANISER);
        admin = user(UserRole.ADMIN);
        concert = new EventCategory();
        concert.setId(UUID.randomUUID());
        concert.setName("Concert");
    }

    @Test
    void createSavesEventForOrganiser() {
        when(categoryRepository.findById(concert.getId())).thenReturn(Optional.of(concert));
        when(eventRepository.saveAndFlush(any(Event.class))).thenAnswer(inv -> {
            Event e = inv.getArgument(0);
            e.setId(UUID.randomUUID());
            return e;
        });

        OrganiserEventResponse response = service.create(request("  Rock Night  ", ""), organiser);

        assertThat(response.title()).isEqualTo("Rock Night");
        assertThat(response.categoryName()).isEqualTo("Concert");
        assertThat(response.coverImageUrl()).isNull();
        assertThat(response.active()).isTrue();
        assertThat(response.ticketCategories()).isEmpty();
    }

    @Test
    void createRejectsUnknownCategory() {
        when(categoryRepository.findById(concert.getId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(request("Rock Night", null), organiser))
                .isInstanceOf(BadRequestException.class);
        verify(eventRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateByOwnerChangesFields() {
        Event event = event(organiser);
        when(eventRepository.findById(event.getId())).thenReturn(Optional.of(event));
        when(categoryRepository.findById(concert.getId())).thenReturn(Optional.of(concert));
        when(ticketCategoryRepository.findByEventIdOrderByPriceAsc(event.getId())).thenReturn(List.of());
        when(mapper.toResponses(anyList())).thenReturn(List.of());

        OrganiserEventResponse response = service.update(event.getId(),
                request("New title", "https://img.test/a.png"), organiser);

        assertThat(response.title()).isEqualTo("New title");
        assertThat(event.getCoverImageUrl()).isEqualTo("https://img.test/a.png");
    }

    @Test
    void adminCanEditAnyEvent() {
        Event event = event(organiser);
        when(eventRepository.findById(event.getId())).thenReturn(Optional.of(event));

        assertThat(service.findEditableEvent(event.getId(), admin)).isSameAs(event);
    }

    @Test
    void otherOrganiserCannotEditEvent() {
        Event event = event(organiser);
        when(eventRepository.findById(event.getId())).thenReturn(Optional.of(event));

        assertThatThrownBy(() -> service.update(event.getId(), request("x", null), otherOrganiser))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void missingEventIsNotFound() {
        UUID id = UUID.randomUUID();
        when(eventRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(id, organiser)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteRemovesEventAndTicketCategoriesWhenNoBookings() {
        Event event = event(organiser);
        List<TicketCategory> categories = List.of(new TicketCategory());
        when(eventRepository.findById(event.getId())).thenReturn(Optional.of(event));
        when(bookingRepository.existsByTicketCategoryEventId(event.getId())).thenReturn(false);
        when(ticketCategoryRepository.findByEventIdOrderByPriceAsc(event.getId())).thenReturn(categories);

        service.delete(event.getId(), organiser);

        verify(ticketCategoryRepository).deleteAll(categories);
        verify(eventRepository).delete(event);
    }

    @Test
    void deleteIsBlockedWhenEventHasBookings() {
        Event event = event(organiser);
        when(eventRepository.findById(event.getId())).thenReturn(Optional.of(event));
        when(bookingRepository.existsByTicketCategoryEventId(event.getId())).thenReturn(true);

        assertThatThrownBy(() -> service.delete(event.getId(), organiser)).isInstanceOf(ConflictException.class);
        verify(eventRepository, never()).delete(any());
    }

    @Test
    void listMyEventsGroupsTicketCategoriesByEvent() {
        Event first = event(organiser);
        Event second = event(organiser);
        TicketCategory vip = new TicketCategory();
        vip.setId(UUID.randomUUID());
        vip.setEvent(first);
        TicketCategoryResponse vipResponse = new TicketCategoryResponse(vip.getId(), "VIP", BigDecimal.TEN,
                10, 8, 1, 2, BigDecimal.valueOf(20));
        when(eventRepository.findByOrganiserWithCategory(organiser.getId())).thenReturn(List.of(first, second));
        when(ticketCategoryRepository.findByEventIdInOrderByPriceAsc(List.of(first.getId(), second.getId())))
                .thenReturn(List.of(vip));
        when(mapper.toResponses(List.of(vip))).thenReturn(List.of(vipResponse));

        List<OrganiserEventResponse> events = service.listMyEvents(organiser);

        assertThat(events).hasSize(2);
        assertThat(events.get(0).ticketCategories()).containsExactly(vipResponse);
        assertThat(events.get(1).ticketCategories()).isEmpty();
    }

    @Test
    void listMyEventsWithNoEventsIsEmpty() {
        when(eventRepository.findByOrganiserWithCategory(organiser.getId())).thenReturn(List.of());

        assertThat(service.listMyEvents(organiser)).isEmpty();
    }

    @Test
    void getMyEventReturnsEventWithItsTicketCategories() {
        Event event = event(organiser);
        TicketCategory vip = new TicketCategory();
        vip.setId(UUID.randomUUID());
        TicketCategoryResponse vipResponse = new TicketCategoryResponse(vip.getId(), "VIP", BigDecimal.TEN,
                10, 10, 0, 0, BigDecimal.ZERO);
        when(eventRepository.findById(event.getId())).thenReturn(Optional.of(event));
        when(ticketCategoryRepository.findByEventIdOrderByPriceAsc(event.getId())).thenReturn(List.of(vip));
        when(mapper.toResponses(List.of(vip))).thenReturn(List.of(vipResponse));

        OrganiserEventResponse response = service.getMyEvent(event.getId(), organiser);

        assertThat(response.id()).isEqualTo(event.getId());
        assertThat(response.categoryName()).isEqualTo("Concert");
        assertThat(response.ticketCategories()).containsExactly(vipResponse);
    }

    @Test
    void getMyEventOfAnotherOrganiserIsForbidden() {
        Event event = event(organiser);
        when(eventRepository.findById(event.getId())).thenReturn(Optional.of(event));

        assertThatThrownBy(() -> service.getMyEvent(event.getId(), otherOrganiser))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void createWithNullCoverImageStoresNull() {
        when(categoryRepository.findById(concert.getId())).thenReturn(Optional.of(concert));
        when(eventRepository.saveAndFlush(any(Event.class))).thenAnswer(inv -> inv.getArgument(0));

        OrganiserEventResponse response = service.create(request("Rock Night", null), organiser);

        assertThat(response.coverImageUrl()).isNull();
    }

    @Test
    void createTrimsCoverImageUrl() {
        when(categoryRepository.findById(concert.getId())).thenReturn(Optional.of(concert));
        when(eventRepository.saveAndFlush(any(Event.class))).thenAnswer(inv -> inv.getArgument(0));

        OrganiserEventResponse response = service.create(request("Rock Night", "  https://img.test/a.png "),
                organiser);

        assertThat(response.coverImageUrl()).isEqualTo("https://img.test/a.png");
    }

    private EventRequest request(String title, String coverUrl) {
        return new EventRequest(title, "Description", OffsetDateTime.now().plusDays(10), "Venue",
                coverUrl, concert.getId());
    }

    private Event event(User owner) {
        Event event = new Event();
        event.setId(UUID.randomUUID());
        event.setOrganiser(owner);
        event.setCategory(concert);
        event.setTitle("Old title");
        return event;
    }

    private static User user(UserRole role) {
        User user = new User(UUID.randomUUID() + "@test.com", "x", "Test " + role, role);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        return user;
    }
}
