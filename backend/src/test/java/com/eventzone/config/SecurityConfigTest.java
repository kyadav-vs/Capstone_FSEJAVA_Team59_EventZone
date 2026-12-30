package com.eventzone.config;

import com.eventzone.constants.UserRole;
import com.eventzone.entity.User;
import com.eventzone.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/** Unit tests for the beans in SecurityConfig that hold logic (user lookup, password check, login). */
@ExtendWith(MockitoExtension.class)
class SecurityConfigTest {

    @Mock private UserRepository userRepository;

    private final SecurityConfig config = new SecurityConfig();
    private final PasswordEncoder encoder = config.passwordEncoder();
    private UserDetailsService users;

    @BeforeEach
    void setUp() {
        users = config.userDetailsService(userRepository);
    }

    private User user(String email, String rawPassword, UserRole role, boolean active) {
        User user = new User(email, encoder.encode(rawPassword), "Test", role);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        user.setActive(active);
        return user;
    }

    @Test
    void passwordEncoderIsBCrypt() {
        assertThat(encoder).isInstanceOf(BCryptPasswordEncoder.class);
        assertThat(encoder.matches("secret", encoder.encode("secret"))).isTrue();
    }

    @Test
    void userDetailsServiceNormalisesEmailAndMapsUserToAccountPrincipal() {
        User account = user("asha@example.com", "password1", UserRole.ORGANISER, true);
        when(userRepository.findByEmailIgnoreCase("asha@example.com")).thenReturn(Optional.of(account));

        UserDetails details = users.loadUserByUsername("  Asha@Example.com ");

        assertThat(details).isInstanceOfSatisfying(AccountPrincipal.class, principal -> {
            assertThat(principal.id()).isEqualTo(account.getId());
            assertThat(principal.getUsername()).isEqualTo("asha@example.com");
            assertThat(principal.getPassword()).isEqualTo(account.getPasswordHash());
            assertThat(principal.isEnabled()).isTrue();
            assertThat(principal.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                    .containsExactly("ROLE_ORGANISER");
        });
    }

    @Test
    void userDetailsServiceMarksDeactivatedUserAsDisabled() {
        when(userRepository.findByEmailIgnoreCase("asha@example.com"))
                .thenReturn(Optional.of(user("asha@example.com", "password1", UserRole.ATTENDEE, false)));

        assertThat(users.loadUserByUsername("asha@example.com").isEnabled()).isFalse();
    }

    @Test
    void userDetailsServiceUsesGenericMessageForUnknownEmail() {
        when(userRepository.findByEmailIgnoreCase(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> users.loadUserByUsername("nobody@example.com"))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessage("Invalid credentials");
    }

    @Test
    void authenticationManagerAcceptsCorrectPassword() {
        when(userRepository.findByEmailIgnoreCase("asha@example.com"))
                .thenReturn(Optional.of(user("asha@example.com", "password1", UserRole.ATTENDEE, true)));
        AuthenticationManager manager = config.authenticationManager(users, encoder);

        Authentication result = manager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated("asha@example.com", "password1"));

        assertThat(result.isAuthenticated()).isTrue();
        assertThat(result.getName()).isEqualTo("asha@example.com");
        assertThat(result.getAuthorities()).extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_ATTENDEE");
    }

    @Test
    void authenticationManagerRejectsWrongPassword() {
        when(userRepository.findByEmailIgnoreCase("asha@example.com"))
                .thenReturn(Optional.of(user("asha@example.com", "password1", UserRole.ATTENDEE, true)));
        AuthenticationManager manager = config.authenticationManager(users, encoder);

        assertThatThrownBy(() -> manager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated("asha@example.com", "wrong-password")))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void authenticationManagerRejectsUnknownUserAsBadCredentials() {
        when(userRepository.findByEmailIgnoreCase(anyString())).thenReturn(Optional.empty());
        AuthenticationManager manager = config.authenticationManager(users, encoder);

        assertThatThrownBy(() -> manager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated("nobody@example.com", "password1")))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void authenticationManagerRejectsDeactivatedUser() {
        when(userRepository.findByEmailIgnoreCase("asha@example.com"))
                .thenReturn(Optional.of(user("asha@example.com", "password1", UserRole.ATTENDEE, false)));
        AuthenticationManager manager = config.authenticationManager(users, encoder);

        assertThatThrownBy(() -> manager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated("asha@example.com", "password1")))
                .isInstanceOf(DisabledException.class);
    }

    // ---------- AccountPrincipal ----------

    @Test
    void accountPrincipalShortConstructorIsEnabled() {
        UUID id = UUID.randomUUID();

        AccountPrincipal principal = new AccountPrincipal(id, "a@b.com", "hash", "ADMIN");

        assertThat(principal.id()).isEqualTo(id);
        assertThat(principal.isEnabled()).isTrue();
        assertThat(principal.isAccountNonLocked()).isTrue();
        assertThat(principal.getAuthorities()).extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_ADMIN");
    }
}
