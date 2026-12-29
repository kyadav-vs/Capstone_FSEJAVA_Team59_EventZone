package com.eventzone.entity;

import com.eventzone.constants.UserRole;
import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "users", uniqueConstraints = { @UniqueConstraint(name = "uk_users_email", columnNames = "email") })
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User {

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	@Column(name = "id", nullable = false, updatable = false)
	private UUID id;

	@Column(name = "email", nullable = false, length = 254)
	private String email;

	@JsonIgnore
	@Column(name = "password_hash", nullable = false, length = 255)
	private String passwordHash;

	@Column(name = "name", nullable = false, length = 150)
	private String name;

	@Enumerated(EnumType.STRING)
	@Column(name = "role", nullable = false, length = 20)
	private UserRole role;

	@CreationTimestamp
	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	/** false = deactivated by an admin; the user cannot log in. Existing rows default to true. */
	@Column(name = "active", nullable = false, columnDefinition = "boolean not null default true")
	private boolean active = true;

	public User(String email, String passwordHash, String name, UserRole role) {

		this.email = email;
		this.passwordHash = passwordHash;
		this.name = name;
		this.role = role;
	}

	public void updateName(String name) {
		this.name = name;
	}

	public void changePassword(String encodedPassword) {
		this.passwordHash = encodedPassword;
	}

	/** Admin: make an attendee an organiser. */
	public void promoteToOrganiser() {
		this.role = UserRole.ORGANISER;
	}

	/** Admin: allow (true) or block (false) login. */
	public void setActive(boolean active) {
		this.active = active;
	}
}