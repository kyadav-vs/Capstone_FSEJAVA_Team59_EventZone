package com.eventzone.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import com.eventzone.entity.Booking;

import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {
	
    List<Booking> findByAttendeeEmailOrderByCreatedAtDescIdDesc(String attendeeEmail);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select booking from Booking booking
            where booking.id = :id and booking.attendeeEmail = :email
            """)
    Optional<Booking> findOwnedBookingForUpdate(Long id, String email);
}
