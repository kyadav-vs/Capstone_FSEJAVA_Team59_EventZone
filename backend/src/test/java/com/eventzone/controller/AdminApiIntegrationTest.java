package com.eventzone.controller;

import com.eventzone.constants.UserRole;
import com.eventzone.entity.Event;
import com.eventzone.entity.EventCategory;
import com.eventzone.entity.User;
import com.eventzone.repository.EventCategoryRepository;
import com.eventzone.repository.EventRepository;
import com.eventzone.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end admin APIs on an in-memory H2 database (no PostgreSQL needed).
 * Also checks that guest, attendee and organiser behaviour is unchanged.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AdminApiIntegrationTest {

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private EventCategoryRepository categories;
    @Autowired private EventRepository events;
    @Autowired private PasswordEncoder passwordEncoder;

    private User admin;
    private User organiser;
    private User attendee;
    private EventCategory concert;

    @BeforeEach
    void setUp() {
        admin = saveUser(UserRole.ADMIN, "x");
        organiser = saveUser(UserRole.ORGANISER, "x");
        attendee = saveUser(UserRole.ATTENDEE, "x");
        concert = saveCategory("Concert");
    }

    // ---------- helpers ----------

    private User saveUser(UserRole role, String rawPassword) {
        return users.save(new User(UUID.randomUUID() + "@test.com", passwordEncoder.encode(rawPassword),
                "Test " + role, role));
    }

    private EventCategory saveCategory(String name) {
        EventCategory c = new EventCategory();
        c.setName(name);
        return categories.save(c);
    }

    private Event saveEvent(String title) {
        Event e = new Event();
        e.setOrganiser(organiser);
        e.setCategory(concert);
        e.setTitle(title);
        e.setDescription("Live music");
        e.setEventDate(OffsetDateTime.now().plusDays(30));
        e.setVenue("HICC Hyderabad");
        return events.save(e);
    }

    private static RequestPostProcessor as(User user) {
        return jwt().jwt(token -> token.subject(user.getEmail()))
                .authorities(new SimpleGrantedAuthority("ROLE_" + user.getRole()));
    }

    private static String nameJson(String name) {
        return "{\"name\":\"" + name + "\"}";
    }

    private static String activeJson(boolean active) {
        return "{\"active\":" + active + "}";
    }

    private static String loginJson(User user, String password) {
        return "{\"email\":\"" + user.getEmail() + "\",\"password_hash\":\"" + password + "\",\"role\":\""
                + user.getRole() + "\"}";
    }

    // ---------- who may call admin APIs ----------

    @Test
    void guestGets401OnAdminApis() throws Exception {
        mvc.perform(get("/api/admin/stats")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/categories").contentType(MediaType.APPLICATION_JSON).content(nameJson("Sports")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void attendeeAndOrganiserGet403OnAdminApis() throws Exception {
        mvc.perform(get("/api/admin/events").with(as(attendee))).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/users").with(as(organiser))).andExpect(status().isForbidden());
        mvc.perform(post("/api/categories").with(as(organiser))
                        .contentType(MediaType.APPLICATION_JSON).content(nameJson("Sports")))
                .andExpect(status().isForbidden());
    }

    // ---------- categories ----------

    @Test
    void adminCreatesRenamesAndDeletesCategory() throws Exception {
        String body = mvc.perform(post("/api/categories").with(as(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(nameJson("Workshop")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Workshop"))
                .andExpect(jsonPath("$.eventCount").value(0))
                .andReturn().getResponse().getContentAsString();
        String id = body.replaceAll(".*\"id\":\"([^\"]+)\".*", "$1");

        mvc.perform(put("/api/categories/{id}", id).with(as(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(nameJson("Masterclass")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Masterclass"));

        mvc.perform(delete("/api/categories/{id}", id).with(as(admin))).andExpect(status().isNoContent());
    }

    @Test
    void duplicateCategoryNameIs409() throws Exception {
        mvc.perform(post("/api/categories").with(as(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(nameJson("CONCERT")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("CATEGORY_NAME_TAKEN"));
    }

    @Test
    void blankCategoryNameIs400() throws Exception {
        mvc.perform(post("/api/categories").with(as(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(nameJson(" ")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));
    }

    @Test
    void categoryUsedByAnEventCannotBeDeleted() throws Exception {
        saveEvent("Rock Night");

        mvc.perform(delete("/api/categories/{id}", concert.getId()).with(as(admin)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("CATEGORY_IN_USE"));
    }

    @Test
    void publicCategoryListStillWorksForGuests() throws Exception {
        mvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Concert"));
    }

    // ---------- events ----------

    @Test
    void deactivatedEventIsHiddenFromPublicAndBackAfterActivation() throws Exception {
        Event event = saveEvent("Rock Night");
        mvc.perform(get("/api/events/{id}", event.getId())).andExpect(status().isOk());

        mvc.perform(put("/api/admin/events/{id}/active", event.getId()).with(as(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(activeJson(false)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/events/{id}", event.getId())).andExpect(status().isNotFound());

        mvc.perform(get("/api/admin/events").with(as(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Rock Night"))
                .andExpect(jsonPath("$[0].active").value(false))
                .andExpect(jsonPath("$[0].organiserName").value("Test ORGANISER"))
                .andExpect(jsonPath("$[0].categoryName").value("Concert"));

        mvc.perform(put("/api/admin/events/{id}/active", event.getId()).with(as(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(activeJson(true)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/events/{id}", event.getId())).andExpect(status().isOk());
    }

    @Test
    void statsReturnsCounts() throws Exception {
        saveEvent("Rock Night");

        mvc.perform(get("/api/admin/stats").with(as(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalEvents").value(1))
                .andExpect(jsonPath("$.activeEvents").value(1))
                .andExpect(jsonPath("$.categories").value(1))
                .andExpect(jsonPath("$.users").value(3));
    }

    // ---------- users ----------

    @Test
    void adminListsUsersWithoutPasswords() throws Exception {
        mvc.perform(get("/api/admin/users").with(as(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].active").value(true))
                .andExpect(jsonPath("$[0].passwordHash").doesNotExist());
    }

    @Test
    void adminPromotesAttendeeToOrganiser() throws Exception {
        mvc.perform(put("/api/admin/users/{id}/role", attendee.getId()).with(as(admin)))
                .andExpect(status().isNoContent());
        mvc.perform(put("/api/admin/users/{id}/role", attendee.getId()).with(as(admin)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("CANNOT_PROMOTE"));
    }

    @Test
    void activeUserCanStillLogIn() throws Exception {
        User user = saveUser(UserRole.ATTENDEE, "Password@1");

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(loginJson(user, "Password@1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists());
    }

    @Test
    void deactivatedUserCannotLogInUntilReactivated() throws Exception {
        User user = saveUser(UserRole.ATTENDEE, "Password@1");

        mvc.perform(put("/api/admin/users/{id}/active", user.getId()).with(as(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(activeJson(false)))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(loginJson(user, "Password@1")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("ACCOUNT_DEACTIVATED"));

        mvc.perform(put("/api/admin/users/{id}/active", user.getId()).with(as(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(activeJson(true)))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(loginJson(user, "Password@1")))
                .andExpect(status().isOk());
    }

    @Test
    void adminAccountCannotBeDeactivated() throws Exception {
        mvc.perform(put("/api/admin/users/{id}/active", admin.getId()).with(as(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(activeJson(false)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("CANNOT_DEACTIVATE_ADMIN"));
    }
}
