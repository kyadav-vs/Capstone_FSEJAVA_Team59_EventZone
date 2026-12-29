package com.eventzone.dto;

import com.eventzone.constants.UserRole;
import com.eventzone.entity.User;

import java.time.Instant;
import java.util.UUID;

/** GET /api/admin/users: one user in the admin Users list (never includes the password hash). */
public record AdminUserResponse(UUID id, String name, String email, UserRole role, Instant createdAt, boolean active) {

    public static AdminUserResponse from(User user) {
        return new AdminUserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole(),
                user.getCreatedAt(), user.isActive());
    }
}
