package com.eventzone.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.springframework.http.HttpStatus;

import com.eventzone.error.ApiException;

@Entity
@Table(name = "ticket_category")
public class TicketCategory {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(name = "event_id", nullable = false)
	private UUID eventId;

	@Column(nullable = false)
	private String name;

	@Column(nullable = false)
	private BigDecimal price;

	@Column(name = "total_seats", nullable = false)
	private int totalSeats;

	@Column(name = "available_seats", nullable = false)
	private int availableSeats;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	protected TicketCategory() {
	}

	public TicketCategory(UUID eventId, String name, BigDecimal price, int totalSeats) {
		this.eventId = eventId;
		this.name = name;
		this.price = price;
		this.totalSeats = totalSeats;
		this.availableSeats = totalSeats;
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
	
	public UUID getId() {
		return id;
	}

	public UUID getEventId() {
		return eventId;
	}

	public String getName() {
		return name;
	}

	public BigDecimal getPrice() {
		return price;
	}

	public int getTotalSeats() {
		return totalSeats;
	}

	public int getAvailableSeats() {
		return availableSeats;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}