package com.eventzone.repository;

import com.eventzone.entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface BookingRepository extends JpaRepository<Booking, UUID> {

    /** Any booking (confirmed or cancelled) still points at this ticket category. */
    boolean existsByTicketCategoryId(UUID ticketCategoryId);

    /** Any booking (confirmed or cancelled) exists for a ticket category of this event. */
    boolean existsByTicketCategoryEventId(UUID eventId);

    /** Number of confirmed bookings and tickets per ticket category, for the organiser dashboard. */
    @Query("""
            select b.ticketCategory.id as ticketCategoryId,
                   count(b) as bookingCount,
                   coalesce(sum(b.quantity), 0) as ticketsBooked
            from Booking b
            where b.ticketCategory.id in :ticketCategoryIds and b.status = 'CONFIRMED'
            group by b.ticketCategory.id
            """)
    List<TicketCategoryBookingStats> findConfirmedStats(
            @Param("ticketCategoryIds") Collection<UUID> ticketCategoryIds);
}
