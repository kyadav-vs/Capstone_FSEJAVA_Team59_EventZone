package com.eventzone.security;

import com.eventzone.constants.UserRole;
import com.eventzone.entity.User;
import com.eventzone.exception.ForbiddenException;
import com.eventzone.exception.UnauthorizedException;
import com.eventzone.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Finds the logged-in user for the current request, from the JWT that Spring Security has already
 * checked (Authorization: Bearer ...). The token's subject is the user's email.
 */
@Service
public class CurrentUserService {

    private final UserRepository userRepository;

    public CurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /** The logged-in user, or 401 if there is none. */
    public User requireUser() {
        return userRepository.findByEmailIgnoreCase(currentUserEmail())
                .orElseThrow(() -> new UnauthorizedException("User not found, please log in again"));
    }

    /** The logged-in user if they have one of the given roles; otherwise 401 / 403. */
    public User requireRole(UserRole... roles) {

        User user = requireUser();

        if (Arrays.stream(roles).noneMatch(role -> role == user.getRole())) {

            String allowedRoles = Arrays.stream(roles)
                    .map(Enum::name)
                    .collect(Collectors.joining(" or "));

            throw new ForbiddenException(
                    "Only " + allowedRoles + " can perform this operation."
            );
        }

        return user;
    }

    /** The email (token subject) of the caller, or 401 when the request has no valid token. */
    private String currentUserEmail() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (!(auth instanceof JwtAuthenticationToken) || auth.getName() == null || auth.getName().isBlank()) {
            throw new UnauthorizedException("Login required");
        }
        return auth.getName();
    }
}
