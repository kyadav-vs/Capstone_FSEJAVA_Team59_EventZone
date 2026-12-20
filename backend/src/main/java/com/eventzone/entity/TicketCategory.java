package com.eventzone.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.springframework.http.HttpStatus;

import com.eventzone.error.ApiException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * A ticket option inside one event (e.g. General, VIP) with its own price and
 * seats.
 */
@Entity
@Table(name = "ticket_category", uniqueConstraints = @UniqueConstraint(name = "ticket_category_event_name_unique", columnNames = {
		"event_id", "name" }))
@Getter
@Setter
@NoArgsConstructor
public class TicketCategory {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "event_id", nullable = false)
	private Event event;

	@Column(nullable = false, length = 100)
	private String name;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal price;

	@Column(name = "total_seats", nullable = false)
	private int totalSeats;

	/** Booking: availableSeats -= quantity. Cancel: availableSeats += quantity. */
	@Column(name = "available_seats", nullable = false)
	private int availableSeats;

	@CreationTimestamp
	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	/** Seats currently held by confirmed bookings. */
	public int getBookedSeats() {
		return totalSeats - availableSeats;
	}

	@PrePersist
	private void setCreationTimestamp() {
		this.createdAt = Instant.now();
	}

	public void reserve(int quantity) {
		if (quantity <= 0) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "quantity: Must be at least 1");
		}
		if (quantity > availableSeats) {
			throw new ApiException(HttpStatus.CONFLICT, "INSUFFICIENT_SEATS",
					"The requested quantity exceeds available seats");
		}
		availableSeats -= quantity;
	}
	
	public void release(int quantity) {
        availableSeats += quantity;
    }

}
