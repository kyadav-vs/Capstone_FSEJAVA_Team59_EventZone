package com.eventzone.security;

import com.eventzone.entity.User;
import com.eventzone.exception.ForbiddenException;
import com.eventzone.exception.UnauthorizedException;
import com.eventzone.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Arrays;
import java.util.UUID;

/**
 * Finds the logged-in user for the current request.
 *
 * TEMPORARY until the JWT auth story is done: the caller is identified by the {@code X-User-Id}
 * header (a users.id UUID). When JWT lands, only {@link #currentUserId()} needs to change, to read
 * the id from the Spring Security context; every controller and service keeps working.
 */
@Service
public class CurrentUserService {

    public static final String USER_ID_HEADER = "X-User-Id";

    private final UserRepository userRepository;

    public CurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /** The logged-in user, or 401 if there is none. */
    public User requireUser() {
        UUID id = currentUserId();
        return userRepository.findById(id)
                .orElseThrow(() -> new UnauthorizedException("User not found, please log in again"));
    }

    /** The logged-in user if they have one of the given roles; otherwise 401 / 403. */
    public User requireRole(String... roles) {
        User user = requireUser();
        if (Arrays.stream(roles).noneMatch(user::hasRole)) {
            throw new ForbiddenException("Only " + String.join(" or ", roles) + " can do this");
        }
        return user;
    }

    private UUID currentUserId() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            throw new UnauthorizedException("Login required");
        }
        HttpServletRequest request = attrs.getRequest();
        String header = request.getHeader(USER_ID_HEADER);
        if (header == null || header.isBlank()) {
            throw new UnauthorizedException("Login required");
        }
        try {
            return UUID.fromString(header.trim());
        } catch (IllegalArgumentException e) {
            throw new UnauthorizedException("Login required");
        }
    }
}
