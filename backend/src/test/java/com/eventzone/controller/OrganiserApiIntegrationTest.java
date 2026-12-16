package com.eventzone.controller;

import com.eventzone.entity.Booking;
import com.eventzone.entity.EventCategory;
import com.eventzone.entity.Role;
import com.eventzone.entity.TicketCategory;
import com.eventzone.entity.User;
import com.eventzone.repository.BookingRepository;
import com.eventzone.repository.EventCategoryRepository;
import com.eventzone.repository.TicketCategoryRepository;
import com.eventzone.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.util.UUID;

import static com.eventzone.security.CurrentUserService.USER_ID_HEADER;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** End-to-end organiser flow against the H2 database. */
@SpringBootTest
@AutoConfigureMockMvc
class OrganiserApiIntegrationTest {

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private UserRepository users;
    @Autowired private EventCategoryRepository categories;
    @Autowired private TicketCategoryRepository ticketCategories;
    @Autowired private BookingRepository bookings;

    private User organiser;
    private User attendee;
    private EventCategory concert;

    @BeforeEach
    void setUp() {
        organiser = saveUser(Role.ORGANISER);
        attendee = saveUser(Role.ATTENDEE);
        concert = new EventCategory();
        concert.setName("Concert-" + UUID.randomUUID());
        concert = categories.save(concert);
    }

    @Test
    void organiserCreatesEventAddsTicketsAndSeesBookingTotals() throws Exception {
        String eventBody = mvc.perform(post("/api/events").header(USER_ID_HEADER, organiser.getId())
                        .contentType(MediaType.APPLICATION_JSON).content(eventJson("Rock Night")))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.title").value("Rock Night"))
                .andExpect(jsonPath("$.active").value(true))
                .andReturn().getResponse().getContentAsString();
        String eventId = json.readTree(eventBody).get("id").asText();

        String ticketBody = mvc.perform(post("/api/events/{id}/ticket-categories", eventId)
                        .header(USER_ID_HEADER, organiser.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"General\",\"price\":999.00,\"totalSeats\":200}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.availableSeats").value(200))
                .andReturn().getResponse().getContentAsString();
        JsonNode ticket = json.readTree(ticketBody);

        // Same name again -> 409
        mvc.perform(post("/api/events/{id}/ticket-categories", eventId).header(USER_ID_HEADER, organiser.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"general\",\"price\":1,\"totalSeats\":1}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("CONFLICT"));

        // Simulate an attendee booking 2 seats (the booking API is a separate story).
        TicketCategory general = ticketCategories.findById(UUID.fromString(ticket.get("id").asText())).orElseThrow();
        general.setAvailableSeats(198);
        ticketCategories.save(general);
        Booking booking = new Booking();
        booking.setUser(attendee);
        booking.setTicketCategory(general);
        booking.setBookingRef("EZ-" + UUID.randomUUID());
        booking.setQuantity(2);
        bookings.save(booking);

        mvc.perform(get("/api/organiser/events").header(USER_ID_HEADER, organiser.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].ticketCategories[0].bookingCount").value(1))
                .andExpect(jsonPath("$[0].ticketCategories[0].ticketsBooked").value(2))
                .andExpect(jsonPath("$[0].ticketCategories[0].revenue").value(1998.00));

        // Capacity can't go below booked seats
        mvc.perform(put("/api/ticket-categories/{id}", general.getId()).header(USER_ID_HEADER, organiser.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"General\",\"price\":999.00,\"totalSeats\":1}"))
                .andExpect(status().isBadRequest());

        mvc.perform(put("/api/ticket-categories/{id}", general.getId()).header(USER_ID_HEADER, organiser.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"General\",\"price\":999.00,\"totalSeats\":100}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableSeats").value(98));

        // Booked event/ticket category can't be deleted
        mvc.perform(delete("/api/ticket-categories/{id}", general.getId()).header(USER_ID_HEADER, organiser.getId()))
                .andExpect(status().isConflict());
        mvc.perform(delete("/api/events/{id}", eventId).header(USER_ID_HEADER, organiser.getId()))
                .andExpect(status().isConflict());
    }

    @Test
    void organiserCanEditAndDeleteUnbookedEvent() throws Exception {
        String body = mvc.perform(post("/api/events").header(USER_ID_HEADER, organiser.getId())
                        .contentType(MediaType.APPLICATION_JSON).content(eventJson("Draft")))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String eventId = json.readTree(body).get("id").asText();
        mvc.perform(post("/api/events/{id}/ticket-categories", eventId).header(USER_ID_HEADER, organiser.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"VIP\",\"price\":10,\"totalSeats\":5}"))
                .andExpect(status().isCreated());

        mvc.perform(put("/api/events/{id}", eventId).header(USER_ID_HEADER, organiser.getId())
                        .contentType(MediaType.APPLICATION_JSON).content(eventJson("Final")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Final"))
                .andExpect(jsonPath("$.ticketCategories[0].name").value("VIP"));

        mvc.perform(delete("/api/events/{id}", eventId).header(USER_ID_HEADER, organiser.getId()))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/organiser/events/{id}", eventId).header(USER_ID_HEADER, organiser.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    void accessRules() throws Exception {
        mvc.perform(post("/api/events").contentType(MediaType.APPLICATION_JSON).content(eventJson("x")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));

        mvc.perform(post("/api/events").header(USER_ID_HEADER, attendee.getId())
                        .contentType(MediaType.APPLICATION_JSON).content(eventJson("x")))
                .andExpect(status().isForbidden());

        String body = mvc.perform(post("/api/events").header(USER_ID_HEADER, organiser.getId())
                        .contentType(MediaType.APPLICATION_JSON).content(eventJson("Mine")))
                .andReturn().getResponse().getContentAsString();
        String eventId = json.readTree(body).get("id").asText();

        User otherOrganiser = saveUser(Role.ORGANISER);
        mvc.perform(put("/api/events/{id}", eventId).header(USER_ID_HEADER, otherOrganiser.getId())
                        .contentType(MediaType.APPLICATION_JSON).content(eventJson("Stolen")))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidEventIsRejectedWithValidationError() throws Exception {
        String body = "{\"title\":\"\",\"description\":\"d\",\"eventDate\":\"2000-01-01T10:00:00Z\","
                + "\"venue\":\"v\",\"categoryId\":\"" + concert.getId() + "\"}";
        mvc.perform(post("/api/events").header(USER_ID_HEADER, organiser.getId())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));
    }

    private String eventJson(String title) {
        return """
                {"title":"%s","description":"Live music","eventDate":"%s","venue":"HICC Hyderabad",
                 "coverImageUrl":"https://picsum.photos/seed/rock/400","categoryId":"%s"}
                """.formatted(title, OffsetDateTime.now().plusDays(30), concert.getId());
    }

    private User saveUser(String role) {
        User user = new User();
        user.setEmail(UUID.randomUUID() + "@test.com");
        user.setPasswordHash("x");
        user.setName("Test " + role);
        user.setRole(role);
        return users.save(user);
    }
}
