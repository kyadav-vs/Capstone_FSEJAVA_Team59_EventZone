package com.eventzone.controller;

import com.eventzone.constants.ErrorConstants.Code;
import com.eventzone.constants.ErrorConstants.Message;
import com.eventzone.dto.LoginRequest;
import com.eventzone.dto.LoginResponse;
import com.eventzone.dto.RegisterRequest;
import com.eventzone.error.ApiException;
import com.eventzone.service.AuthService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web-layer tests for {@link AuthController}: real security filter chain, validation and error handlers,
 * with {@link AuthService} mocked. Runs on the in-memory H2 "test" profile.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthControllerTest {

	@Autowired private MockMvc mvc;
	@MockitoBean private AuthService authService;

	private static final String VALID_REGISTER = """
			{"name":"Asha Rao","email":"asha@example.com","password":"secret123"}
			""";
	private static final String VALID_LOGIN = """
			{"email":"asha@example.com","password_hash":"password1","role":"ATTENDEE"}
			""";

	// ------------------------------------------------------------------ register

	@Test
	void registerReturns201AndPassesRequestToService() throws Exception {
		mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(VALID_REGISTER))
				.andExpect(status().isCreated())
				.andExpect(content().string(""));

		verify(authService).registerUser(new RegisterRequest("Asha Rao", "asha@example.com", "secret123"));
	}

	@Test
	void registerIsPublic() throws Exception {
		// No jwt() on the request: an anonymous caller may register
		mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(VALID_REGISTER))
				.andExpect(status().isCreated());
	}

	@Test
	void registerRejectsInvalidBodyWith400WithoutCallingService() throws Exception {
		String invalid = """
				{"name":"","email":"not-an-email","password":"123"}
				""";

		mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(invalid))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("email")))
				.andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("name")))
				.andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("password")));

		verifyNoInteractions(authService);
	}

	@Test
	void registerRejectsMalformedJsonWith400() throws Exception {
		mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("{not json"))
				.andExpect(status().isBadRequest());

		verifyNoInteractions(authService);
	}

	@Test
	void registerReturns409WhenEmailAlreadyRegistered() throws Exception {
		doThrow(new ApiException(HttpStatus.CONFLICT, Code.EMAIL_ALREADY_REGISTERED, Message.EMAIL_ALREADY_REGISTERED))
				.when(authService).registerUser(any());

		mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(VALID_REGISTER))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.error").value(Code.EMAIL_ALREADY_REGISTERED))
				.andExpect(jsonPath("$.message").value(Message.EMAIL_ALREADY_REGISTERED))
				.andExpect(jsonPath("$.path").value("/api/auth/register"));
	}

	// ------------------------------------------------------------------ login

	@Test
	void loginReturnsTokenFromService() throws Exception {
		when(authService.login(any())).thenReturn(new LoginResponse("signed.jwt.token"));

		mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(VALID_LOGIN))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.token").value("signed.jwt.token"));

		verify(authService).login(new LoginRequest("asha@example.com", "password1", "ATTENDEE"));
	}

	@Test
	void loginRejectsMissingFieldsWith400() throws Exception {
		mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));

		verifyNoInteractions(authService);
	}

	@Test
	void loginRejectsPasswordShorterThan8CharactersWith400() throws Exception {
		String shortPassword = """
				{"email":"asha@example.com","password_hash":"short","role":"ATTENDEE"}
				""";

		mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(shortPassword))
				.andExpect(status().isBadRequest());

		verifyNoInteractions(authService);
	}

	@Test
	void loginReturns401ForBadCredentials() throws Exception {
		when(authService.login(any())).thenThrow(new BadCredentialsException("bad"));

		mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(VALID_LOGIN))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.error").value(Code.INVALID_CREDENTIALS));
	}

	@Test
	void loginReturns403ForDeactivatedAccount() throws Exception {
		when(authService.login(any())).thenThrow(new DisabledException("disabled"));

		mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(VALID_LOGIN))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.error").value("ACCOUNT_DEACTIVATED"));
	}

	@Test
	void loginReturns400ForWrongRole() throws Exception {
		when(authService.login(any()))
				.thenThrow(new ApiException(HttpStatus.BAD_REQUEST, Code.WRONG_ROLE, Message.WRONG_ROLE));

		mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(VALID_LOGIN))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error").value(Code.WRONG_ROLE))
				.andExpect(jsonPath("$.message").value(Message.WRONG_ROLE));
	}

	@Test
	void loginOnlyAcceptsPost() throws Exception {
		mvc.perform(get("/api/auth/login")).andExpect(status().is4xxClientError());

		verifyNoInteractions(authService);
	}

	// ------------------------------------------------------------------ logout

	@Test
	void logoutReturns204AndPassesCallersTokenToService() throws Exception {
		Instant expiresAt = Instant.now().plusSeconds(600);

		mvc.perform(post("/api/auth/logout")
						.with(jwt().jwt(token -> token.subject("asha@example.com").jti("token-123")
								.expiresAt(expiresAt))))
				.andExpect(status().isNoContent());

		ArgumentCaptor<Jwt> captor = ArgumentCaptor.forClass(Jwt.class);
		verify(authService).logout(captor.capture());
		assertThat(captor.getValue().getId()).isEqualTo("token-123");
		assertThat(captor.getValue().getSubject()).isEqualTo("asha@example.com");
		assertThat(captor.getValue().getExpiresAt()).isEqualTo(expiresAt);
	}

	@Test
	void logoutRequiresAuthentication() throws Exception {
		mvc.perform(post("/api/auth/logout")).andExpect(status().isUnauthorized());

		verifyNoInteractions(authService);
	}

	@Test
	void logoutReturns401WhenServiceRejectsToken() throws Exception {
		doThrow(new ApiException(HttpStatus.UNAUTHORIZED, Code.INVALID_TOKEN, Message.INVALID_TOKEN))
				.when(authService).logout(any());

		mvc.perform(post("/api/auth/logout").with(jwt()))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.error").value(Code.INVALID_TOKEN));
	}
}
