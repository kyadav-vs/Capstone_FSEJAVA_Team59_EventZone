package com.eventzone.security;

import com.eventzone.constants.UserRole;
import com.eventzone.entity.User;
import com.eventzone.exception.ForbiddenException;
import com.eventzone.exception.UnauthorizedException;
import com.eventzone.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CurrentUserServiceTest {

    private static final String EMAIL = "org@test.com";

    @Mock private UserRepository userRepository;

    private CurrentUserService service;

    @BeforeEach
    void setUp() {
        service = new CurrentUserService(userRepository);
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private static void authenticate(Authentication authentication) {
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    private static JwtAuthenticationToken jwtFor(String subject) {
        Jwt jwt = Jwt.withTokenValue("t").header("alg", "HS256").subject(subject).build();
        return new JwtAuthenticationToken(jwt, List.of());
    }

    private static JwtAuthenticationToken jwtWithName(String name) {
        JwtAuthenticationToken token = mock(JwtAuthenticationToken.class);
        when(token.getName()).thenReturn(name);
        return token;
    }

    // ---------- requireUser ----------

    @Test
    void requireUserReturnsUserForTokenSubject() {
        User user = new User(EMAIL, "hash", "Org", UserRole.ORGANISER);
        authenticate(jwtFor(EMAIL));
        when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(user));

        assertThat(service.requireUser()).isSameAs(user);
    }

    @Test
    void requireUserIs401WhenUserNoLongerExists() {
        authenticate(jwtFor(EMAIL));
        when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.requireUser())
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("User not found, please log in again");
    }

    @Test
    void requireUserIs401WithoutAuthentication() {
        assertThatThrownBy(() -> service.requireUser())
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Login required");
        verifyNoInteractions(userRepository);
    }

    @Test
    void requireUserIs401ForNonJwtAuthentication() {
        authenticate(UsernamePasswordAuthenticationToken.authenticated(EMAIL, null, List.of()));

        assertThatThrownBy(() -> service.requireUser())
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Login required");
        verifyNoInteractions(userRepository);
    }

    @Test
    void requireUserIs401WhenTokenHasNoName() {
        authenticate(jwtWithName(null));

        assertThatThrownBy(() -> service.requireUser()).isInstanceOf(UnauthorizedException.class);
        verifyNoInteractions(userRepository);
    }

    @Test
    void requireUserIs401WhenTokenNameIsBlank() {
        authenticate(jwtWithName("   "));

        assertThatThrownBy(() -> service.requireUser()).isInstanceOf(UnauthorizedException.class);
        verifyNoInteractions(userRepository);
    }

    // ---------- requireRole ----------

    @Test
    void requireRoleReturnsUserWithAllowedRole() {
        User admin = new User(EMAIL, "hash", "Admin", UserRole.ADMIN);
        authenticate(jwtFor(EMAIL));
        when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(admin));

        assertThat(service.requireRole(UserRole.ORGANISER, UserRole.ADMIN)).isSameAs(admin);
    }

    @Test
    void requireRoleIs403ListingAllowedRoles() {
        authenticate(jwtFor(EMAIL));
        when(userRepository.findByEmailIgnoreCase(EMAIL))
                .thenReturn(Optional.of(new User(EMAIL, "hash", "Attendee", UserRole.ATTENDEE)));

        assertThatThrownBy(() -> service.requireRole(UserRole.ORGANISER, UserRole.ADMIN))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("Only ORGANISER or ADMIN can perform this operation.");
    }
}
