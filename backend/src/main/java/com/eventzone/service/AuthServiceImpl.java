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

import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Slf4j
@Validated
@Service
public class AuthServiceImpl implements AuthService {

	private static final Duration TOKEN_TTL = Duration.ofMinutes(15);
	private static final int MAX_PASSWORD_BYTES = 72;

	private final UserRepository userRepository;
	private final RevokedTokenRepository revokedTokens;
	private final PasswordEncoder passwordEncoder;
	private final AuthenticationManager authenticationManager;
	private final JwtEncoder jwtEncoder;
	private final String issuer;
	private final String audience;

	AuthServiceImpl(UserRepository userRepository, RevokedTokenRepository revokedTokens, PasswordEncoder passwordEncoder,
			AuthenticationManager authenticationManager, JwtEncoder jwtEncoder,
			@Value("${eventzone.jwt.issuer}") String issuer, @Value("${eventzone.jwt.audience}") String audience) {
		this.userRepository = userRepository;
		this.revokedTokens = revokedTokens;
		this.passwordEncoder = passwordEncoder;
		this.authenticationManager = authenticationManager;
		this.jwtEncoder = jwtEncoder;
		this.issuer = issuer;
		this.audience = audience;
	}

	@Override
	@Transactional
	public void registerUser(RegisterRequest request) {
		log.debug("Processing user registration");

		validatePassword(request.password());

		String email = normalizeEmail(request.email());

		if (userRepository.existsByEmailIgnoreCase(email)) {
			log.warn("User registration failed: email already registered");
			throw new ApiException(HttpStatus.CONFLICT, Code.EMAIL_ALREADY_REGISTERED,
					Message.EMAIL_ALREADY_REGISTERED);
		}

		User user = new User(email, passwordEncoder.encode(request.password()), request.name().strip(),
				UserRole.ATTENDEE);

		try {
			userRepository.saveAndFlush(user);

		} catch (DataIntegrityViolationException ex) {
			log.error("Failed to save user registration details", ex);
			throw new ApiException(HttpStatus.CONFLICT, Code.DATA_INTEGRITY_VIOLATION,
					Message.DATA_INTEGRITY_VIOLATION);
		}

		log.info("User registration processed successfully. User ID: {}", user.getId());
	}

	private void validatePassword(String password) {

		if (exceedsPasswordLimit(password)) {
			log.warn("User registration failed: password exceeds permitted length");
			throw new ApiException(HttpStatus.BAD_REQUEST, Code.VALIDATION_ERROR, Message.PASSWORD_LENGTH_EXCEEDED);
		}
	}

	@Override
	public LoginResponse login(LoginRequest request) {

		log.debug("Processing user login request");

		if (exceedsPasswordLimit(request.password_hash())) {
			throw new BadCredentialsException(Message.INVALID_CREDENTIALS);
		}

		Authentication authentication = authenticateUser(request);
		List<String> roles = extractRoles(authentication);

		if (!roles.contains(request.role())) {
			log.warn("Login failed: invalid role selected");
			throw new ApiException(HttpStatus.BAD_REQUEST, Code.WRONG_ROLE, Message.WRONG_ROLE);
		}

		String token = generateJwtToken(authentication, roles);
		log.info("User authenticated successfully");
		return new LoginResponse(token);
	}

	private Authentication authenticateUser(LoginRequest request) {
		String email = normalizeEmail(request.email());
		return authenticationManager
				.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(email, request.password_hash()));
	}

	private List<String> extractRoles(Authentication authentication) {

		return authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority)
				.filter(authority -> authority != null && authority.startsWith("ROLE_"))
				.map(authority -> authority.substring(5)).toList();
	}

	private String generateJwtToken(Authentication authentication, List<String> roles) {

		Instant now = Instant.now();

		JwtClaimsSet claims = JwtClaimsSet.builder().issuer(issuer).audience(List.of(audience))
				.subject(authentication.getName()).claim("roles", roles).id(UUID.randomUUID().toString()).issuedAt(now)
				.expiresAt(now.plus(TOKEN_TTL)).build();

		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();

		return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
	}

	@Override
	@Transactional
	public void logout(Jwt jwt) {

		log.debug("Processing user logout request");

		String tokenId = jwt.getId();
		Instant expiresAt = jwt.getExpiresAt();

		if (tokenId == null || tokenId.isBlank() || expiresAt == null) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, Code.INVALID_TOKEN, Message.INVALID_TOKEN);
		}

		if (!expiresAt.isAfter(Instant.now())) {
			log.debug("Logout skipped because the token has expired");
			return;
		}

		revokedTokens.revoke(tokenId, expiresAt);

		log.info("User logout processed successfully");
	}

	private String normalizeEmail(String email) {
		return email.strip().toLowerCase(Locale.ROOT);
	}

	private boolean exceedsPasswordLimit(String password) {
		return password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES;
	}
}
