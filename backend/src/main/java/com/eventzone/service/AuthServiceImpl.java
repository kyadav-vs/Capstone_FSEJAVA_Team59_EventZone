package com.eventzone.service;

import com.eventzone.constants.UserRole;
import com.eventzone.dto.LoginResponse;
import com.eventzone.dto.RegisterRequest;
import com.eventzone.entity.User;
import com.eventzone.error.ApiException;
import com.eventzone.repository.AccountRepository;
import com.eventzone.repository.RevokedTokenRepository;

import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Slf4j
@Service
public class AuthServiceImpl implements AuthService {

	private static final Duration TOKEN_TTL = Duration.ofMinutes(15);
	private static final int MAX_PASSWORD_BYTES = 72;

	private final AccountRepository accounts;
	private final RevokedTokenRepository revokedTokens;
	private final PasswordEncoder passwordEncoder;
	private final AuthenticationManager authenticationManager;
	private final JwtEncoder jwtEncoder;
	private final String issuer;
	private final String audience;

	AuthServiceImpl(AccountRepository accounts, RevokedTokenRepository revokedTokens, PasswordEncoder passwordEncoder,
			AuthenticationManager authenticationManager, JwtEncoder jwtEncoder,
			@Value("${eventzone.jwt.issuer}") String issuer, @Value("${eventzone.jwt.audience}") String audience) {
		this.accounts = accounts;
		this.revokedTokens = revokedTokens;
		this.passwordEncoder = passwordEncoder;
		this.authenticationManager = authenticationManager;
		this.jwtEncoder = jwtEncoder;
		this.issuer = issuer;
		this.audience = audience;
	}

	@Override
	public void registerUser(RegisterRequest request) {
		
		if (exceedsPasswordLimit(request.password())) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
					"password: Must fit within 72 UTF-8 bytes");
		}

		// Stored lower-case so login (which normalizes the same way) can find the account
		String normalizedEmail = normalizeEmail(request.email());
		if (accounts.findByEmail(normalizedEmail).isPresent()) {
			throw emailAlreadyRegistered();
		}

		// Always a fresh entity: the client cannot choose the id or the role
		User user = new User(normalizedEmail, request.name().strip(), passwordEncoder.encode(request.password()),
				UserRole.ATTENDEE);
		try {
			accounts.saveAndFlush(user);
		} catch (DataIntegrityViolationException exception) {
			// Two registrations for the same email at the same time: the unique constraint rejects the second
			throw emailAlreadyRegistered();
		}
	}

	private static ApiException emailAlreadyRegistered() {
		return new ApiException(HttpStatus.CONFLICT, "EMAIL_ALREADY_REGISTERED", "Email is already registered");
	}

	@Override
	public LoginResponse login(String email, String password) {
		if (exceedsPasswordLimit(password)) {
			throw new BadCredentialsException("Invalid credentials");
		}

		var authentication = authenticationManager
				.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(normalizeEmail(email), password));
		List<String> roles = authentication.getAuthorities().stream()
				.map(authority -> authority.getAuthority().replaceFirst("^ROLE_", "")).toList();
		Instant now = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder().issuer(issuer).audience(List.of(audience))
				.subject(authentication.getName()).claim("roles", roles).id(UUID.randomUUID().toString()).issuedAt(now)
				.expiresAt(now.plus(TOKEN_TTL)).build();
		String token = jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
				.getTokenValue();
		return new LoginResponse(token);
	}

	@Override
	@Transactional
	public void logout(Jwt jwt) {
		revokedTokens.deleteExpired(Instant.now());
		revokedTokens.revoke(jwt.getId(), jwt.getExpiresAt());
	}

	private String normalizeEmail(String email) {
		return email.strip().toLowerCase(Locale.ROOT);
	}

	private boolean exceedsPasswordLimit(String password) {
		return password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES;
	}
}
