package com.eventzone.service;

import com.eventzone.constants.ErrorConstants.Code;
import com.eventzone.constants.ErrorConstants.Message;
import com.eventzone.constants.UserRole;
import com.eventzone.dto.LoginRequest;
import com.eventzone.dto.LoginResponse;
import com.eventzone.dto.RegisterRequest;
import com.eventzone.entity.User;
import com.eventzone.error.ApiException;
import com.eventzone.repository.RevokedTokenRepository;
import com.eventzone.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

	private static final String ISSUER = "eventzone-auth";
	private static final String AUDIENCE = "eventzone-api";
	/** 73 ASCII characters = 73 UTF-8 bytes, one over the BCrypt limit. */
	private static final String TOO_LONG_PASSWORD = "a".repeat(73);

	@Mock private UserRepository userRepository;
	@Mock private RevokedTokenRepository revokedTokens;
	@Mock private PasswordEncoder passwordEncoder;
	@Mock private AuthenticationManager authenticationManager;
	@Mock private JwtEncoder jwtEncoder;

	private AuthServiceImpl service;

	@BeforeEach
	void setUp() {
		service = new AuthServiceImpl(userRepository, revokedTokens, passwordEncoder, authenticationManager,
				jwtEncoder, ISSUER, AUDIENCE);
	}

	private static void assertApiError(Throwable thrown, HttpStatus status, String code, String message) {
		assertThat(thrown).isInstanceOfSatisfying(ApiException.class, ex -> {
			assertThat(ex.status()).isEqualTo(status);
			assertThat(ex.code()).isEqualTo(code);
			assertThat(ex.getMessage()).isEqualTo(message);
		});
	}

	private static Authentication authenticated(String email, String... authorities) {
		return UsernamePasswordAuthenticationToken.authenticated(email, null,
				java.util.Arrays.stream(authorities).map(SimpleGrantedAuthority::new).toList());
	}

	private static Jwt encodedJwt(String value) {
		Instant now = Instant.now();
		return Jwt.withTokenValue(value).header("alg", "HS256").claim("sub", "x").issuedAt(now)
				.expiresAt(now.plusSeconds(60)).build();
	}

	private static Jwt jwt(String id, Instant expiresAt) {
		Jwt.Builder builder = Jwt.withTokenValue("token").header("alg", "HS256").subject("user@test.com");
		if (id != null) {
			builder.jti(id);
		}
		if (expiresAt != null) {
			builder.issuedAt(expiresAt.minusSeconds(900)).expiresAt(expiresAt);
		}
		return builder.build();
	}

	// ------------------------------------------------------------------ registerUser

	@Nested
	class RegisterUser {

		@Test
		void savesNewAttendeeWithNormalisedEmailEncodedPasswordAndTrimmedName() {
			RegisterRequest request = new RegisterRequest("  Asha Rao  ", "  Asha@Example.COM ", "secret123");
			when(userRepository.existsByEmailIgnoreCase("asha@example.com")).thenReturn(false);
			when(passwordEncoder.encode("secret123")).thenReturn("encoded-hash");

			service.registerUser(request);

			ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
			verify(userRepository).saveAndFlush(saved.capture());
			User user = saved.getValue();
			assertThat(user.getEmail()).isEqualTo("asha@example.com");
			assertThat(user.getPasswordHash()).isEqualTo("encoded-hash");
			assertThat(user.getName()).isEqualTo("Asha Rao");
			assertThat(user.getRole()).isEqualTo(UserRole.ATTENDEE);
			assertThat(user.isActive()).isTrue();
		}

		@Test
		void rejectsAlreadyRegisteredEmailWithConflict() {
			RegisterRequest request = new RegisterRequest("Asha", "asha@example.com", "secret123");
			when(userRepository.existsByEmailIgnoreCase("asha@example.com")).thenReturn(true);

			Throwable thrown = catchThrowable(() -> service.registerUser(request));

			assertApiError(thrown, HttpStatus.CONFLICT, Code.EMAIL_ALREADY_REGISTERED,
					Message.EMAIL_ALREADY_REGISTERED);
			verify(userRepository, never()).saveAndFlush(any());
			verifyNoInteractions(passwordEncoder);
		}

		@Test
		void rejectsPasswordLongerThan72BytesBeforeTouchingTheDatabase() {
			RegisterRequest request = new RegisterRequest("Asha", "asha@example.com", TOO_LONG_PASSWORD);

			Throwable thrown = catchThrowable(() -> service.registerUser(request));

			assertApiError(thrown, HttpStatus.BAD_REQUEST, Code.VALIDATION_ERROR, Message.PASSWORD_LENGTH_EXCEEDED);
			verifyNoInteractions(userRepository, passwordEncoder);
		}

		@Test
		void countsPasswordLengthInUtf8BytesNotCharacters() {
			// 25 characters x 3 bytes each = 75 bytes: under 72 chars but over 72 bytes
			RegisterRequest request = new RegisterRequest("Asha", "asha@example.com", "€".repeat(25));

			Throwable thrown = catchThrowable(() -> service.registerUser(request));

			assertApiError(thrown, HttpStatus.BAD_REQUEST, Code.VALIDATION_ERROR, Message.PASSWORD_LENGTH_EXCEEDED);
		}

		@Test
		void acceptsPasswordOfExactly72Bytes() {
			String password = "a".repeat(72);
			RegisterRequest request = new RegisterRequest("Asha", "asha@example.com", password);
			when(userRepository.existsByEmailIgnoreCase("asha@example.com")).thenReturn(false);
			when(passwordEncoder.encode(password)).thenReturn("hash");

			service.registerUser(request);

			verify(userRepository).saveAndFlush(any(User.class));
		}

		@Test
		void mapsDataIntegrityViolationOnSaveToConflict() {
			RegisterRequest request = new RegisterRequest("Asha", "asha@example.com", "secret123");
			when(userRepository.existsByEmailIgnoreCase("asha@example.com")).thenReturn(false);
			when(passwordEncoder.encode("secret123")).thenReturn("hash");
			when(userRepository.saveAndFlush(any(User.class)))
					.thenThrow(new DataIntegrityViolationException("uk_users_email"));

			Throwable thrown = catchThrowable(() -> service.registerUser(request));

			assertApiError(thrown, HttpStatus.CONFLICT, Code.DATA_INTEGRITY_VIOLATION,
					Message.DATA_INTEGRITY_VIOLATION);
		}
	}

	// ------------------------------------------------------------------ login

	@Nested
	class Login {

		@Test
		void returnsSignedTokenWhenCredentialsAndRoleMatch() {
			LoginRequest request = new LoginRequest(" User@Test.com ", "password1", "ATTENDEE");
			when(authenticationManager.authenticate(any()))
					.thenReturn(authenticated("user@test.com", "ROLE_ATTENDEE"));
			when(jwtEncoder.encode(any())).thenReturn(encodedJwt("signed.jwt.token"));

			LoginResponse response = service.login(request);

			assertThat(response.token()).isEqualTo("signed.jwt.token");
		}

		@Test
		void authenticatesWithNormalisedEmailAndRawPassword() {
			LoginRequest request = new LoginRequest("  User@Test.COM ", "password1", "ATTENDEE");
			when(authenticationManager.authenticate(any()))
					.thenReturn(authenticated("user@test.com", "ROLE_ATTENDEE"));
			when(jwtEncoder.encode(any())).thenReturn(encodedJwt("t"));

			service.login(request);

			ArgumentCaptor<Authentication> attempt = ArgumentCaptor.forClass(Authentication.class);
			verify(authenticationManager).authenticate(attempt.capture());
			assertThat(attempt.getValue().getPrincipal()).isEqualTo("user@test.com");
			assertThat(attempt.getValue().getCredentials()).isEqualTo("password1");
			assertThat(attempt.getValue().isAuthenticated()).isFalse();
		}

		@Test
		void buildsTokenWithExpectedClaimsAndHs256Header() {
			LoginRequest request = new LoginRequest("org@test.com", "password1", "ORGANISER");
			when(authenticationManager.authenticate(any()))
					.thenReturn(authenticated("org@test.com", "ROLE_ORGANISER", "SOME_OTHER_AUTHORITY"));
			when(jwtEncoder.encode(any())).thenReturn(encodedJwt("t"));

			Instant before = Instant.now();
			service.login(request);

			ArgumentCaptor<JwtEncoderParameters> params = ArgumentCaptor.forClass(JwtEncoderParameters.class);
			verify(jwtEncoder).encode(params.capture());
			JwtClaimsSet claims = params.getValue().getClaims();

			assertThat(params.getValue().getJwsHeader().getAlgorithm()).isEqualTo(MacAlgorithm.HS256);
			assertThat(claims.getSubject()).isEqualTo("org@test.com");
			assertThat(claims.getAudience()).containsExactly(AUDIENCE);
			assertThat(claims.getClaimAsString("iss")).isEqualTo(ISSUER);
			assertThat(claims.getId()).isNotBlank();
			// Only ROLE_ authorities become roles, without the prefix
			assertThat(claims.<List<String>>getClaim("roles")).containsExactly("ORGANISER");
			assertThat(claims.getIssuedAt()).isBetween(before.minusSeconds(1), Instant.now());
			assertThat(Duration.between(claims.getIssuedAt(), claims.getExpiresAt()))
					.isEqualTo(Duration.ofMinutes(15));
		}

		@Test
		void ignoresAuthoritiesWithNullName() {
			LoginRequest request = new LoginRequest("user@test.com", "password1", "ATTENDEE");
			org.springframework.security.core.GrantedAuthority nullAuthority = () -> null;
			Authentication auth = UsernamePasswordAuthenticationToken.authenticated("user@test.com", null,
					List.of(nullAuthority, new SimpleGrantedAuthority("ROLE_ATTENDEE")));
			when(authenticationManager.authenticate(any())).thenReturn(auth);
			when(jwtEncoder.encode(any())).thenReturn(encodedJwt("t"));

			service.login(request);

			ArgumentCaptor<JwtEncoderParameters> params = ArgumentCaptor.forClass(JwtEncoderParameters.class);
			verify(jwtEncoder).encode(params.capture());
			assertThat(params.getValue().getClaims().<List<String>>getClaim("roles")).containsExactly("ATTENDEE");
		}

		@Test
		void eachLoginGetsAUniqueTokenId() {
			LoginRequest request = new LoginRequest("user@test.com", "password1", "ATTENDEE");
			when(authenticationManager.authenticate(any()))
					.thenReturn(authenticated("user@test.com", "ROLE_ATTENDEE"));
			when(jwtEncoder.encode(any())).thenReturn(encodedJwt("t"));

			service.login(request);
			service.login(request);

			ArgumentCaptor<JwtEncoderParameters> params = ArgumentCaptor.forClass(JwtEncoderParameters.class);
			verify(jwtEncoder, org.mockito.Mockito.times(2)).encode(params.capture());
			assertThat(params.getAllValues().get(0).getClaims().getId())
					.isNotEqualTo(params.getAllValues().get(1).getClaims().getId());
		}

		@Test
		void rejectsWrongRoleWithBadRequestAndIssuesNoToken() {
			LoginRequest request = new LoginRequest("user@test.com", "password1", "ADMIN");
			when(authenticationManager.authenticate(any()))
					.thenReturn(authenticated("user@test.com", "ROLE_ATTENDEE"));

			Throwable thrown = catchThrowable(() -> service.login(request));

			assertApiError(thrown, HttpStatus.BAD_REQUEST, Code.WRONG_ROLE, Message.WRONG_ROLE);
			verifyNoInteractions(jwtEncoder);
		}

		@Test
		void roleCheckIsCaseSensitive() {
			LoginRequest request = new LoginRequest("user@test.com", "password1", "attendee");
			when(authenticationManager.authenticate(any()))
					.thenReturn(authenticated("user@test.com", "ROLE_ATTENDEE"));

			Throwable thrown = catchThrowable(() -> service.login(request));

			assertApiError(thrown, HttpStatus.BAD_REQUEST, Code.WRONG_ROLE, Message.WRONG_ROLE);
		}

		@Test
		void propagatesBadCredentialsFromAuthenticationManager() {
			LoginRequest request = new LoginRequest("user@test.com", "wrongpass", "ATTENDEE");
			when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));

			assertThatThrownBy(() -> service.login(request)).isInstanceOf(BadCredentialsException.class);
			verifyNoInteractions(jwtEncoder);
		}

		@Test
		void propagatesDisabledExceptionForDeactivatedUser() {
			LoginRequest request = new LoginRequest("user@test.com", "password1", "ATTENDEE");
			when(authenticationManager.authenticate(any())).thenThrow(new DisabledException("disabled"));

			assertThatThrownBy(() -> service.login(request)).isInstanceOf(DisabledException.class);
		}

		@Test
		void rejectsOverlongPasswordAsBadCredentialsWithoutAuthenticating() {
			LoginRequest request = new LoginRequest("user@test.com", TOO_LONG_PASSWORD, "ATTENDEE");

			assertThatThrownBy(() -> service.login(request)).isInstanceOf(BadCredentialsException.class)
					.hasMessage(Message.INVALID_CREDENTIALS);
			verifyNoInteractions(authenticationManager, jwtEncoder);
		}
	}

	// ------------------------------------------------------------------ logout

	@Nested
	class Logout {

		@Test
		void revokesUnexpiredToken() {
			Instant expiresAt = Instant.now().plusSeconds(600);

			service.logout(jwt("token-id-1", expiresAt));

			verify(revokedTokens).revoke("token-id-1", expiresAt);
		}

		@Test
		void skipsRevocationForAlreadyExpiredToken() {
			service.logout(jwt("token-id-1", Instant.now().minusSeconds(5)));

			verify(revokedTokens, never()).revoke(anyString(), any());
		}

		@Test
		void rejectsTokenWithoutId() {
			Throwable thrown = catchThrowable(() -> service.logout(jwt(null, Instant.now().plusSeconds(600))));

			assertApiError(thrown, HttpStatus.UNAUTHORIZED, Code.INVALID_TOKEN, Message.INVALID_TOKEN);
			verifyNoInteractions(revokedTokens);
		}

		@Test
		void rejectsTokenWithBlankId() {
			Throwable thrown = catchThrowable(() -> service.logout(jwt("   ", Instant.now().plusSeconds(600))));

			assertApiError(thrown, HttpStatus.UNAUTHORIZED, Code.INVALID_TOKEN, Message.INVALID_TOKEN);
			verifyNoInteractions(revokedTokens);
		}

		@Test
		void rejectsTokenWithoutExpiry() {
			Throwable thrown = catchThrowable(() -> service.logout(jwt("token-id-1", null)));

			assertApiError(thrown, HttpStatus.UNAUTHORIZED, Code.INVALID_TOKEN, Message.INVALID_TOKEN);
			verifyNoInteractions(revokedTokens);
		}
	}
}
