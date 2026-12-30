package com.eventzone.controller;

import com.eventzone.constants.UserRole;
import com.eventzone.dto.TicketCategoryRequest;
import com.eventzone.dto.TicketCategoryResponse;
import com.eventzone.entity.User;
import com.eventzone.exception.BadRequestException;
import com.eventzone.exception.ConflictException;
import com.eventzone.exception.ForbiddenException;
import com.eventzone.security.CurrentUserService;
import com.eventzone.service.TicketCategoryService;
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

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Organiser ticket-category endpoints. Service and current-user lookup mocked; real security and errors. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TicketCategoryControllerTest {

    @Autowired private MockMvc mvc;
    @MockitoBean private TicketCategoryService ticketCategoryService;
    @MockitoBean private CurrentUserService currentUser;

    private final UUID eventId = UUID.randomUUID();
    private final UUID ticketId = UUID.randomUUID();
    private User organiser;

    @BeforeEach
    void setUp() {
        organiser = new User("org@test.com", "hash", "Org", UserRole.ORGANISER);
    }

    private static RequestPostProcessor loggedIn() {
        return jwt().jwt(token -> token.subject("org@test.com"));
    }

    private TicketCategoryResponse response(String name, int total, int available) {
        return new TicketCategoryResponse(ticketId, name, new BigDecimal("1500.00"), total, available, 1,
                total - available, new BigDecimal("1500.00").multiply(BigDecimal.valueOf(total - available)));
    }

    private static final String VIP_JSON = """
            {"name":"VIP","price":1500.00,"totalSeats":50}
            """;

    @Test
    void listReturnsCategoriesOfOrganisersEvent() throws Exception {
        when(currentUser.requireRole(UserRole.ORGANISER)).thenReturn(organiser);
        when(ticketCategoryService.listForEvent(eventId, organiser)).thenReturn(List.of(response("VIP", 50, 45)));

        mvc.perform(get("/api/organiser/events/{eventId}/ticket-categories", eventId).with(loggedIn()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("VIP"))
                .andExpect(jsonPath("$[0].ticketsBooked").value(5))
                .andExpect(jsonPath("$[0].revenue").value(7500.00));
    }

    @Test
    void listIs403ForSomeoneElsesEvent() throws Exception {
        when(currentUser.requireRole(UserRole.ORGANISER)).thenReturn(organiser);
        when(ticketCategoryService.listForEvent(eventId, organiser))
                .thenThrow(new ForbiddenException("You can only manage ticket categories of your own events"));

        mvc.perform(get("/api/organiser/events/{eventId}/ticket-categories", eventId).with(loggedIn()))
                .andExpect(status().isForbidden());
    }

    @Test
    void listRequiresLogin() throws Exception {
        mvc.perform(get("/api/organiser/events/{eventId}/ticket-categories", eventId))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(ticketCategoryService, currentUser);
    }

    @Test
    void createReturns201() throws Exception {
        when(currentUser.requireRole(UserRole.ORGANISER)).thenReturn(organiser);
        TicketCategoryRequest request = new TicketCategoryRequest("VIP", new BigDecimal("1500.00"), 50);
        when(ticketCategoryService.create(eventId, request, organiser)).thenReturn(response("VIP", 50, 50));

        mvc.perform(post("/api/events/{eventId}/ticket-categories", eventId).with(loggedIn())
                        .contentType(MediaType.APPLICATION_JSON).content(VIP_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(ticketId.toString()))
                .andExpect(jsonPath("$.availableSeats").value(50));
    }

    @Test
    void createRejectsInvalidBody() throws Exception {
        mvc.perform(post("/api/events/{eventId}/ticket-categories", eventId).with(loggedIn())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\",\"price\":-1,\"totalSeats\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));

        verifyNoInteractions(ticketCategoryService);
    }

    @Test
    void createIs409ForDuplicateName() throws Exception {
        when(currentUser.requireRole(UserRole.ORGANISER)).thenReturn(organiser);
        when(ticketCategoryService.create(eventId, new TicketCategoryRequest("VIP", new BigDecimal("1500.00"), 50),
                organiser)).thenThrow(new ConflictException("Ticket category 'VIP' already exists for this event"));

        mvc.perform(post("/api/events/{eventId}/ticket-categories", eventId).with(loggedIn())
                        .contentType(MediaType.APPLICATION_JSON).content(VIP_JSON))
                .andExpect(status().isConflict());
    }

    @Test
    void updateReturnsUpdatedCategory() throws Exception {
        when(currentUser.requireRole(UserRole.ORGANISER)).thenReturn(organiser);
        when(ticketCategoryService.update(ticketId, new TicketCategoryRequest("VIP", new BigDecimal("1500.00"), 50),
                organiser)).thenReturn(response("VIP", 50, 40));

        mvc.perform(put("/api/ticket-categories/{id}", ticketId).with(loggedIn())
                        .contentType(MediaType.APPLICATION_JSON).content(VIP_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableSeats").value(40));
    }

    @Test
    void updateIs400WhenCapacityBelowBookedSeats() throws Exception {
        when(currentUser.requireRole(UserRole.ORGANISER)).thenReturn(organiser);
        when(ticketCategoryService.update(ticketId, new TicketCategoryRequest("VIP", new BigDecimal("1500.00"), 50),
                organiser)).thenThrow(new BadRequestException("Total seats cannot be less than the 60 seats already booked"));

        mvc.perform(put("/api/ticket-categories/{id}", ticketId).with(loggedIn())
                        .contentType(MediaType.APPLICATION_JSON).content(VIP_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"));
    }

    @Test
    void deleteReturns204() throws Exception {
        when(currentUser.requireRole(UserRole.ORGANISER)).thenReturn(organiser);

        mvc.perform(delete("/api/ticket-categories/{id}", ticketId).with(loggedIn()))
                .andExpect(status().isNoContent());

        verify(ticketCategoryService).delete(ticketId, organiser);
    }

    @Test
    void deleteIs409WhenCategoryHasBookings() throws Exception {
        when(currentUser.requireRole(UserRole.ORGANISER)).thenReturn(organiser);
        doThrow(new ConflictException("This ticket category already has bookings and cannot be deleted"))
                .when(ticketCategoryService).delete(ticketId, organiser);

        mvc.perform(delete("/api/ticket-categories/{id}", ticketId).with(loggedIn()))
                .andExpect(status().isConflict());
    }
}
