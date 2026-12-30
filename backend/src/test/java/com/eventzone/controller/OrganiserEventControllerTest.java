package com.eventzone.controller;

import com.eventzone.constants.UserRole;
import com.eventzone.dto.EventRequest;
import com.eventzone.dto.OrganiserEventResponse;
import com.eventzone.entity.User;
import com.eventzone.exception.ConflictException;
import com.eventzone.exception.ForbiddenException;
import com.eventzone.exception.ResourceNotFoundException;
import com.eventzone.security.CurrentUserService;
import com.eventzone.service.OrganiserEventService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Organiser event endpoints. Service and current-user lookup mocked; real security and error handling. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OrganiserEventControllerTest {

    @Autowired private MockMvc mvc;
    @MockitoBean private OrganiserEventService eventService;
    @MockitoBean private CurrentUserService currentUser;

    private final UUID eventId = UUID.randomUUID();
    private final UUID categoryId = UUID.randomUUID();
    private User organiser;

    @BeforeEach
    void setUp() {
        organiser = new User("org@test.com", "hash", "Org", UserRole.ORGANISER);
    }

    private static RequestPostProcessor loggedIn() {
        return jwt().jwt(token -> token.subject("org@test.com"));
    }

    private OrganiserEventResponse response(String title) {
        return new OrganiserEventResponse(eventId, title, "Live music", OffsetDateTime.now().plusDays(10), "HICC",
                null, categoryId, "Concert", true, OffsetDateTime.now(), List.of());
    }

    private String eventJson(String title) {
        return """
                {"title":"%s","description":"Live music","eventDate":"%s","venue":"HICC",
                 "coverImageUrl":"https://img.test/a.png","categoryId":"%s"}
                """.formatted(title, OffsetDateTime.now().plusDays(10), categoryId);
    }

    @Test
    void myEventsListsOrganisersEvents() throws Exception {
        when(currentUser.requireRole(UserRole.ORGANISER)).thenReturn(organiser);
        when(eventService.listMyEvents(organiser)).thenReturn(List.of(response("Rock")));

        mvc.perform(get("/api/organiser/events").with(loggedIn()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Rock"));
    }

    @Test
    void myEventsRequiresLogin() throws Exception {
        mvc.perform(get("/api/organiser/events")).andExpect(status().isUnauthorized());

        verifyNoInteractions(eventService, currentUser);
    }

    @Test
    void myEventsIs403ForAttendee() throws Exception {
        when(currentUser.requireRole(UserRole.ORGANISER))
                .thenThrow(new ForbiddenException("Only ORGANISER can perform this operation."));

        mvc.perform(get("/api/organiser/events").with(loggedIn()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));

        verifyNoInteractions(eventService);
    }

    @Test
    void myEventReturnsOneEventForOrganiserOrAdmin() throws Exception {
        when(currentUser.requireRole(UserRole.ORGANISER, UserRole.ADMIN)).thenReturn(organiser);
        when(eventService.getMyEvent(eventId, organiser)).thenReturn(response("Rock"));

        mvc.perform(get("/api/organiser/events/{id}", eventId).with(loggedIn()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(eventId.toString()))
                .andExpect(jsonPath("$.title").value("Rock"));
    }

    @Test
    void myEventIs404WhenMissing() throws Exception {
        when(currentUser.requireRole(UserRole.ORGANISER, UserRole.ADMIN)).thenReturn(organiser);
        when(eventService.getMyEvent(eventId, organiser)).thenThrow(new ResourceNotFoundException("Event not found"));

        mvc.perform(get("/api/organiser/events/{id}", eventId).with(loggedIn()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Event not found"));
    }

    @Test
    void createReturns201WithLocationHeader() throws Exception {
        when(currentUser.requireRole(UserRole.ORGANISER)).thenReturn(organiser);
        when(eventService.create(any(EventRequest.class), eq(organiser))).thenReturn(response("Rock"));

        mvc.perform(post("/api/events").with(loggedIn())
                        .contentType(MediaType.APPLICATION_JSON).content(eventJson("Rock")))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/events/" + eventId)))
                .andExpect(jsonPath("$.title").value("Rock"));
    }

    @Test
    void createRejectsInvalidBody() throws Exception {
        mvc.perform(post("/api/events").with(loggedIn())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));

        verifyNoInteractions(eventService);
    }

    @Test
    void updateReturnsUpdatedEvent() throws Exception {
        when(currentUser.requireRole(UserRole.ORGANISER, UserRole.ADMIN)).thenReturn(organiser);
        when(eventService.update(eq(eventId), any(EventRequest.class), eq(organiser))).thenReturn(response("New"));

        mvc.perform(put("/api/events/{id}", eventId).with(loggedIn())
                        .contentType(MediaType.APPLICATION_JSON).content(eventJson("New")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("New"));
    }

    @Test
    void deleteReturns204() throws Exception {
        when(currentUser.requireRole(UserRole.ORGANISER, UserRole.ADMIN)).thenReturn(organiser);

        mvc.perform(delete("/api/events/{id}", eventId).with(loggedIn()))
                .andExpect(status().isNoContent());

        verify(eventService).delete(eventId, organiser);
    }

    @Test
    void deleteIs409WhenEventHasBookings() throws Exception {
        when(currentUser.requireRole(UserRole.ORGANISER, UserRole.ADMIN)).thenReturn(organiser);
        doThrow(new ConflictException("This event already has bookings and cannot be deleted"))
                .when(eventService).delete(eventId, organiser);

        mvc.perform(delete("/api/events/{id}", eventId).with(loggedIn()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("CONFLICT"));
    }
}
