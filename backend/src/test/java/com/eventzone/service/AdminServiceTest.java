package com.eventzone.service;

import com.eventzone.constants.BookingStatus;
import com.eventzone.constants.UserRole;
import com.eventzone.dto.AdminStatsResponse;
import com.eventzone.dto.AdminEventResponse;
import com.eventzone.dto.TicketCategoryResponse;
import com.eventzone.entity.Event;
import com.eventzone.entity.EventCategory;
import com.eventzone.entity.TicketCategory;
import com.eventzone.entity.User;
import com.eventzone.error.ApiException;
import com.eventzone.mapper.TicketCategoryMapper;
import com.eventzone.repository.BookingRepository;
import com.eventzone.repository.EventCategoryRepository;
import com.eventzone.repository.EventRepository;
import com.eventzone.repository.TicketCategoryRepository;
import com.eventzone.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock private EventRepository eventRepository;
    @Mock private EventCategoryRepository categoryRepository;
    @Mock private TicketCategoryRepository ticketCategoryRepository;
    @Mock private BookingRepository bookingRepository;
    @Mock private UserRepository userRepository;
    @Mock private TicketCategoryMapper ticketCategoryMapper;

    private AdminService service;
    private final UUID id = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new AdminService(eventRepository, categoryRepository, ticketCategoryRepository, bookingRepository,
                userRepository, ticketCategoryMapper);
    }

    private static User user(UserRole role) {
        return new User("someone@test.com", "hash", "Someone", role);
    }

    private static void assertApiError(Throwable thrown, HttpStatus status, String code) {
        assertThat(thrown).isInstanceOfSatisfying(ApiException.class, ex -> {
            assertThat(ex.status()).isEqualTo(status);
            assertThat(ex.code()).isEqualTo(code);
        });
    }

    @Test
    void statsCountsEverything() {
        when(eventRepository.count()).thenReturn(10L);
        when(eventRepository.countByActiveTrue()).thenReturn(8L);
        when(categoryRepository.count()).thenReturn(4L);
        when(bookingRepository.countByStatus(BookingStatus.CONFIRMED)).thenReturn(25L);
        when(userRepository.count()).thenReturn(12L);

        AdminStatsResponse stats = service.getStats();

        assertThat(stats).isEqualTo(new AdminStatsResponse(10, 8, 4, 25, 12));
    }

    @Test
    void listAllEventsIsEmptyWhenThereAreNoEvents() {
        when(eventRepository.findAllForAdmin()).thenReturn(List.of());

        assertThat(service.listAllEvents()).isEmpty();
    }

    @Test
    void listAllEventsAttachesEachTicketCategoryToItsEvent() {
        User organiser = user(UserRole.ORGANISER);
        EventCategory concert = new EventCategory();
        concert.setId(UUID.randomUUID());
        concert.setName("Concert");
        Event first = adminEvent(organiser, concert, "First");
        Event second = adminEvent(organiser, concert, "Second");
        TicketCategory vip = new TicketCategory();
        vip.setId(UUID.randomUUID());
        vip.setEvent(first);
        TicketCategoryResponse vipResponse = new TicketCategoryResponse(vip.getId(), "VIP", BigDecimal.TEN, 10, 8,
                1, 2, BigDecimal.valueOf(20));
        when(eventRepository.findAllForAdmin()).thenReturn(List.of(first, second));
        when(ticketCategoryRepository.findByEventIdInOrderByPriceAsc(List.of(first.getId(), second.getId())))
                .thenReturn(List.of(vip));
        when(ticketCategoryMapper.toResponses(List.of(vip))).thenReturn(List.of(vipResponse));

        List<AdminEventResponse> events = service.listAllEvents();

        assertThat(events).extracting(AdminEventResponse::title).containsExactly("First", "Second");
        assertThat(events.get(0).ticketCategories()).containsExactly(vipResponse);
        assertThat(events.get(1).ticketCategories()).isEmpty();
        assertThat(events.get(0).organiserName()).isEqualTo("Someone");
        assertThat(events.get(0).categoryName()).isEqualTo("Concert");
    }

    private static Event adminEvent(User organiser, EventCategory category, String title) {
        Event event = new Event();
        event.setId(UUID.randomUUID());
        event.setOrganiser(organiser);
        event.setCategory(category);
        event.setTitle(title);
        return event;
    }

    @Test
    void setEventActiveDeactivatesEvent() {
        Event event = new Event();
        when(eventRepository.findById(id)).thenReturn(Optional.of(event));

        service.setEventActive(id, false);

        assertThat(event.isActive()).isFalse();
    }

    @Test
    void setEventActiveUnknownEventIsNotFound() {
        when(eventRepository.findById(id)).thenReturn(Optional.empty());

        assertApiError(catchThrowable(() -> service.setEventActive(id, false)), HttpStatus.NOT_FOUND,
                "EVENT_NOT_FOUND");
    }

    @Test
    void promoteMakesAttendeeAnOrganiser() {
        User attendee = user(UserRole.ATTENDEE);
        when(userRepository.findById(id)).thenReturn(Optional.of(attendee));

        service.promoteToOrganiser(id);

        assertThat(attendee.getRole()).isEqualTo(UserRole.ORGANISER);
    }

    @Test
    void promoteRejectsNonAttendee() {
        when(userRepository.findById(id)).thenReturn(Optional.of(user(UserRole.ADMIN)));

        assertApiError(catchThrowable(() -> service.promoteToOrganiser(id)), HttpStatus.CONFLICT, "CANNOT_PROMOTE");
    }

    @Test
    void deactivateBlocksAttendee() {
        User attendee = user(UserRole.ATTENDEE);
        when(userRepository.findById(id)).thenReturn(Optional.of(attendee));

        service.setUserActive(id, false);

        assertThat(attendee.isActive()).isFalse();
    }

    @Test
    void adminCannotBeDeactivated() {
        User admin = user(UserRole.ADMIN);
        when(userRepository.findById(id)).thenReturn(Optional.of(admin));

        assertApiError(catchThrowable(() -> service.setUserActive(id, false)), HttpStatus.CONFLICT,
                "CANNOT_DEACTIVATE_ADMIN");
        assertThat(admin.isActive()).isTrue();
    }

    @Test
    void unknownUserIsNotFound() {
        when(userRepository.findById(id)).thenReturn(Optional.empty());

        assertApiError(catchThrowable(() -> service.setUserActive(id, true)), HttpStatus.NOT_FOUND, "USER_NOT_FOUND");
    }
}
