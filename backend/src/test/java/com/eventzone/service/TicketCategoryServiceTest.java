package com.eventzone.service;

import com.eventzone.dto.TicketCategoryRequest;
import com.eventzone.dto.TicketCategoryResponse;
import com.eventzone.entity.Event;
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
import com.eventzone.repository.EventRepository;
import com.eventzone.repository.TicketCategoryBookingStats;
import com.eventzone.repository.TicketCategoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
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
class TicketCategoryServiceTest {

    @Mock private EventRepository eventRepository;
    @Mock private TicketCategoryRepository ticketCategoryRepository;
    @Mock private BookingRepository bookingRepository;

    private TicketCategoryService service;
    private User organiser;
    private Event event;

    @BeforeEach
    void setUp() {
        // Real mapper so booking totals are tested too.
        service = new TicketCategoryService(eventRepository, ticketCategoryRepository, bookingRepository,
                new TicketCategoryMapper(bookingRepository));
        organiser = user(UserRole.ORGANISER);
        event = new Event();
        event.setId(UUID.randomUUID());
        event.setOrganiser(organiser);
    }

    @Test
    void createSetsAvailableSeatsToTotal() {
        when(eventRepository.findById(event.getId())).thenReturn(Optional.of(event));
        when(ticketCategoryRepository.existsByEventIdAndNameIgnoreCase(event.getId(), "VIP")).thenReturn(false);
        when(ticketCategoryRepository.save(any(TicketCategory.class))).thenAnswer(inv -> {
            TicketCategory t = inv.getArgument(0);
            t.setId(UUID.randomUUID());
            return t;
        });
        when(bookingRepository.findConfirmedStats(anyList())).thenReturn(List.of());

        TicketCategoryResponse response = service.create(event.getId(),
                new TicketCategoryRequest(" VIP ", new BigDecimal("2499.00"), 50), organiser);

        assertThat(response.name()).isEqualTo("VIP");
        assertThat(response.totalSeats()).isEqualTo(50);
        assertThat(response.availableSeats()).isEqualTo(50);
        assertThat(response.ticketsBooked()).isZero();
        assertThat(response.revenue()).isEqualByComparingTo("0");
    }

    @Test
    void createRejectsDuplicateName() {
        when(eventRepository.findById(event.getId())).thenReturn(Optional.of(event));
        when(ticketCategoryRepository.existsByEventIdAndNameIgnoreCase(event.getId(), "VIP")).thenReturn(true);

        assertThatThrownBy(() -> service.create(event.getId(),
                new TicketCategoryRequest("VIP", BigDecimal.ONE, 5), organiser))
                .isInstanceOf(ConflictException.class);
        verify(ticketCategoryRepository, never()).save(any());
    }

    @Test
    void createOnSomeoneElsesEventIsForbidden() {
        User other = user(UserRole.ORGANISER);
        when(eventRepository.findById(event.getId())).thenReturn(Optional.of(event));

        assertThatThrownBy(() -> service.create(event.getId(),
                new TicketCategoryRequest("VIP", BigDecimal.ONE, 5), other))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void createOnMissingEventIsNotFound() {
        UUID id = UUID.randomUUID();
        when(eventRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(id, new TicketCategoryRequest("VIP", BigDecimal.ONE, 5), organiser))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateKeepsBookedSeatsAndShowsTotals() {
        TicketCategory general = category(200, 150); // 50 seats booked
        when(ticketCategoryRepository.findByIdForUpdate(general.getId())).thenReturn(Optional.of(general));
        when(bookingRepository.findConfirmedStats(List.of(general.getId())))
                .thenReturn(List.of(stats(general.getId(), 20, 50)));

        TicketCategoryResponse response = service.update(general.getId(),
                new TicketCategoryRequest("General", new BigDecimal("1000.00"), 120), organiser);

        assertThat(response.totalSeats()).isEqualTo(120);
        assertThat(response.availableSeats()).isEqualTo(70);
        assertThat(response.bookingCount()).isEqualTo(20);
        assertThat(response.ticketsBooked()).isEqualTo(50);
        assertThat(response.revenue()).isEqualByComparingTo("50000.00");
    }

    @Test
    void updateCannotDropBelowBookedSeats() {
        TicketCategory general = category(200, 150);
        when(ticketCategoryRepository.findByIdForUpdate(general.getId())).thenReturn(Optional.of(general));

        assertThatThrownBy(() -> service.update(general.getId(),
                new TicketCategoryRequest("General", BigDecimal.TEN, 49), organiser))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("50");
    }

    @Test
    void updateRejectsNameUsedByAnotherCategory() {
        TicketCategory general = category(200, 200);
        when(ticketCategoryRepository.findByIdForUpdate(general.getId())).thenReturn(Optional.of(general));
        when(ticketCategoryRepository.existsByEventIdAndNameIgnoreCaseAndIdNot(event.getId(), "VIP", general.getId()))
                .thenReturn(true);

        assertThatThrownBy(() -> service.update(general.getId(),
                new TicketCategoryRequest("VIP", BigDecimal.TEN, 200), organiser))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void deleteWithoutBookingsRemovesCategory() {
        TicketCategory general = category(10, 10);
        when(ticketCategoryRepository.findByIdForUpdate(general.getId())).thenReturn(Optional.of(general));
        when(bookingRepository.existsByTicketCategoryId(general.getId())).thenReturn(false);

        service.delete(general.getId(), organiser);

        verify(ticketCategoryRepository).delete(general);
    }

    @Test
    void deleteWithBookingsIsBlocked() {
        TicketCategory general = category(10, 8);
        when(ticketCategoryRepository.findByIdForUpdate(general.getId())).thenReturn(Optional.of(general));
        when(bookingRepository.existsByTicketCategoryId(general.getId())).thenReturn(true);

        assertThatThrownBy(() -> service.delete(general.getId(), organiser)).isInstanceOf(ConflictException.class);
        verify(ticketCategoryRepository, never()).delete(any());
    }

    @Test
    void listForEventReturnsCategoriesWithTotals() {
        TicketCategory general = category(10, 7);
        when(eventRepository.findById(event.getId())).thenReturn(Optional.of(event));
        when(ticketCategoryRepository.findByEventIdOrderByPriceAsc(event.getId())).thenReturn(List.of(general));
        when(bookingRepository.findConfirmedStats(List.of(general.getId())))
                .thenReturn(List.of(stats(general.getId(), 2, 3)));

        List<TicketCategoryResponse> list = service.listForEvent(event.getId(), organiser);

        assertThat(list).singleElement().satisfies(r -> {
            assertThat(r.bookingCount()).isEqualTo(2);
            assertThat(r.revenue()).isEqualByComparingTo("300");
        });
    }

    @Test
    void updateOfMissingCategoryIsNotFound() {
        UUID missing = UUID.randomUUID();
        when(ticketCategoryRepository.findByIdForUpdate(missing)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(missing, new TicketCategoryRequest("VIP", BigDecimal.TEN, 10),
                organiser)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteOfMissingCategoryIsNotFound() {
        UUID missing = UUID.randomUUID();
        when(ticketCategoryRepository.findByIdForUpdate(missing)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(missing, organiser)).isInstanceOf(ResourceNotFoundException.class);
        verify(ticketCategoryRepository, never()).delete(any());
    }

    private TicketCategory category(int total, int available) {
        TicketCategory t = new TicketCategory();
        t.setId(UUID.randomUUID());
        t.setEvent(event);
        t.setName("General");
        t.setPrice(new BigDecimal("100"));
        t.setTotalSeats(total);
        t.setAvailableSeats(available);
        return t;
    }

    private static TicketCategoryBookingStats stats(UUID id, long bookings, long tickets) {
        return new TicketCategoryBookingStats() {
            public UUID getTicketCategoryId() { return id; }
            public long getBookingCount() { return bookings; }
            public long getTicketsBooked() { return tickets; }
        };
    }

    /** User has no setters: build it with its constructor and give it an id as if it were saved. */
    private static User user(UserRole role) {
        User user = new User(UUID.randomUUID() + "@test.com", "x", "Test " + role, role);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        return user;
    }
}
