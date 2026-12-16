package com.eventzone.service;

import com.eventzone.dto.TicketCategoryResponse;
import com.eventzone.entity.TicketCategory;
import com.eventzone.repository.BookingRepository;
import com.eventzone.repository.TicketCategoryBookingStats;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Builds {@link TicketCategoryResponse}s, adding confirmed-booking totals from the booking table. */
@Component
public class TicketCategoryMapper {

    private final BookingRepository bookingRepository;

    public TicketCategoryMapper(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    public List<TicketCategoryResponse> toResponses(Collection<TicketCategory> categories) {
        if (categories.isEmpty()) {
            return List.of();
        }
        List<UUID> ids = categories.stream().map(TicketCategory::getId).toList();
        Map<UUID, TicketCategoryBookingStats> stats = bookingRepository.findConfirmedStats(ids).stream()
                .collect(Collectors.toMap(TicketCategoryBookingStats::getTicketCategoryId, Function.identity()));
        return categories.stream().map(c -> toResponse(c, stats.get(c.getId()))).toList();
    }

    public TicketCategoryResponse toResponse(TicketCategory category) {
        return toResponses(List.of(category)).get(0);
    }

    private TicketCategoryResponse toResponse(TicketCategory c, TicketCategoryBookingStats stats) {
        long bookings = stats == null ? 0 : stats.getBookingCount();
        long tickets = stats == null ? 0 : stats.getTicketsBooked();
        return new TicketCategoryResponse(c.getId(), c.getName(), c.getPrice(), c.getTotalSeats(),
                c.getAvailableSeats(), bookings, tickets, c.getPrice().multiply(BigDecimal.valueOf(tickets)));
    }
}
