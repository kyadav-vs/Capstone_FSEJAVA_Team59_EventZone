package com.eventzone.entity;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.eventzone.constants.BookingStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Data
@NoArgsConstructor
@Entity
@Table(name = "bookings")
public class Booking {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "attendee_email", nullable = false, length = 254)
	private String attendeeEmail;

	@Column(name = "ticket_category_id", nullable = false)
	private UUID ticketCategoryId;
						
	@Column(nullable = false)
	private int quantity;

	@Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
	private BigDecimal unitPrice;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private BookingStatus status = BookingStatus.CONFIRMED;;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	public void cancel() {
		status = BookingStatus.CANCELLED;
	}

	public Booking(String attendeeEmail2, @NotNull(message = "Field is required") UUID ticketCategoryId2,
			@Positive(message = "Must be at least 1") int quantity2, BigDecimal price, Instant truncatedTo) {
	}

}
