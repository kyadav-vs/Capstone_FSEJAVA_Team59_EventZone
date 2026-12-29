package com.eventzone.config;

import com.eventzone.error.SecurityErrors;
import com.eventzone.repository.UserRepository;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Locale;

@Configuration
@EnableMethodSecurity // enables @PreAuthorize("hasRole('ADMIN')") etc. on controllers/services
class SecurityConfig {

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, SecurityErrors errors) throws Exception {
		return http.csrf(AbstractHttpConfigurer::disable).formLogin(AbstractHttpConfigurer::disable)
				.httpBasic(AbstractHttpConfigurer::disable).logout(AbstractHttpConfigurer::disable)
				.requestCache(AbstractHttpConfigurer::disable)
				// Uses the CORS rules from WebConfig, so browser preflight (OPTIONS) requests are answered
				.cors(Customizer.withDefaults())
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(auth -> auth
						.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
						.requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login").permitAll()
						// Swagger UI and the OpenAPI document
						.requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
						// Anyone may browse events (public pages: Home, Event Detail)
						.requestMatchers(HttpMethod.GET, "/api/events", "/api/events/**", "/api/categories").permitAll()
						// "Is the backend running?" check (no data, safe to expose)
						.requestMatchers(HttpMethod.GET, "/api/health").permitAll()
						.anyRequest().authenticated())
				.exceptionHandling(config -> config.authenticationEntryPoint(errors).accessDeniedHandler(errors))
				.oauth2ResourceServer(resource -> resource.authenticationEntryPoint(errors).accessDeniedHandler(errors)
						.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))
				.build();
	}

	/** Maps the token's "roles" claim (e.g. ["ADMIN"]) to Spring authorities (ROLE_ADMIN). */
	private static JwtAuthenticationConverter jwtAuthenticationConverter() {
		var authorities = new JwtGrantedAuthoritiesConverter();
		authorities.setAuthoritiesClaimName("roles");
		authorities.setAuthorityPrefix("ROLE_");
		var converter = new JwtAuthenticationConverter();
		converter.setJwtGrantedAuthoritiesConverter(authorities);
		return converter;
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	/**
	 * Loads a user from the "users" table for login. Returns an AccountPrincipal, which keeps the
	 * user's UUID alongside email, BCrypt hash and role (as ROLE_ATTENDEE / ROLE_ORGANISER / ROLE_ADMIN).
	 */
	@Bean
	UserDetailsService userDetailsService(UserRepository userRepository) {
		return email -> userRepository.findByEmailIgnoreCase(email.strip().toLowerCase(Locale.ROOT))
				.map(account -> new AccountPrincipal(account.getId(), account.getEmail(),
						account.getPasswordHash(), account.getRole().name(), account.isActive()))
				// Same message as a wrong password, so the response never reveals which emails exist
				.orElseThrow(() -> new UsernameNotFoundException("Invalid credentials"));
	}

	@Bean
	AuthenticationManager authenticationManager(UserDetailsService users, PasswordEncoder encoder) {
		var provider = new DaoAuthenticationProvider(users);
		provider.setPasswordEncoder(encoder);
		return new ProviderManager(provider);
	}
}
