package com.eventzone.entity;

import com.eventzone.constants.BookingStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Positive;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "booking")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Booking {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false, updatable = false)
	private User user;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "ticket_category_id", nullable = false, updatable = false)
	private TicketCategory ticketCategory;

	@Column(name = "booking_ref", nullable = false, unique = true, updatable = false, length = 64)
	private String bookingRef;

	@Positive(message = "Booking quantity must be greater than zero")
	@Column(nullable = false, updatable = false)
	private int quantity;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private BookingStatus status = BookingStatus.CONFIRMED;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	public Booking(User user, TicketCategory ticketCategory, String bookingRef, int quantity) {

		this.user = user;
		this.ticketCategory = ticketCategory;
		this.bookingRef = bookingRef;
		this.quantity = quantity;
	}

	@PrePersist
	private void prePersist() {
		if (createdAt == null) {
			createdAt = Instant.now();
		}
	}

	public void cancel() {
		this.status = BookingStatus.CANCELLED;
	}

	public boolean isCancelled() {
		return this.status == BookingStatus.CANCELLED;
	}
}