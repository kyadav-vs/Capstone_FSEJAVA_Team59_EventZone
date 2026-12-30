package com.eventzone.controller;

import com.eventzone.dto.EventCategoryResponse;
import com.eventzone.dto.EventDetailResponse;
import com.eventzone.dto.EventSummaryResponse;
import com.eventzone.dto.PublicTicketCategoryResponse;
import com.eventzone.error.ApiException;
import com.eventzone.service.EventCatalogService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Public catalog endpoints: no login needed. Service mocked; real security and error handling. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EventCatalogControllerTest {

    @Autowired private MockMvc mvc;
    @MockitoBean private EventCatalogService catalogService;

    private final UUID eventId = UUID.randomUUID();
    private final UUID categoryId = UUID.randomUUID();

    private EventSummaryResponse summary(String title) {
        return new EventSummaryResponse(UUID.randomUUID(), title, categoryId, "Concert",
                OffsetDateTime.parse("2027-01-15T19:30:00+05:30"), "HICC", null, new BigDecimal("500"),
                new BigDecimal("2000"));
    }

    @Test
    void listEventsIsPublicAndReturnsSummaries() throws Exception {
        when(catalogService.listEvents(null, null, null)).thenReturn(List.of(summary("Rock"), summary("Jazz")));

        mvc.perform(get("/api/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].title").value("Rock"))
                .andExpect(jsonPath("$[0].categoryName").value("Concert"))
                .andExpect(jsonPath("$[0].minPrice").value(500))
                .andExpect(jsonPath("$[0].maxPrice").value(2000));
    }

    @Test
    void listEventsPassesFilterAndSortParameters() throws Exception {
        when(catalogService.listEvents(categoryId, "rock", "price-low")).thenReturn(List.of());

        mvc.perform(get("/api/events").param("categoryId", categoryId.toString()).param("search", "rock")
                        .param("sort", "price-low"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        verify(catalogService).listEvents(categoryId, "rock", "price-low");
    }

    @Test
    void listEventsRejectsInvalidCategoryId() throws Exception {
        mvc.perform(get("/api/events").param("categoryId", "not-a-uuid"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(catalogService);
    }

    @Test
    void getEventIsPublicAndReturnsDetail() throws Exception {
        UUID ticketId = UUID.randomUUID();
        when(catalogService.getEvent(eventId)).thenReturn(new EventDetailResponse(eventId, "Rock", "Live music",
                OffsetDateTime.parse("2027-01-15T19:30:00+05:30"), "HICC", "https://img.test/a.png", categoryId,
                "Concert", "Olivia", List.of(new PublicTicketCategoryResponse(ticketId, "VIP",
                        new BigDecimal("2000"), 50, 10))));

        mvc.perform(get("/api/events/{id}", eventId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(eventId.toString()))
                .andExpect(jsonPath("$.organiserName").value("Olivia"))
                .andExpect(jsonPath("$.ticketCategories[0].name").value("VIP"))
                .andExpect(jsonPath("$.ticketCategories[0].availableSeats").value(10));
    }

    @Test
    void getEventReturns404WhenServiceSaysNotFound() throws Exception {
        when(catalogService.getEvent(any()))
                .thenThrow(new ApiException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Event was not found."));

        mvc.perform(get("/api/events/{id}", eventId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("EVENT_NOT_FOUND"))
                .andExpect(jsonPath("$.path").value("/api/events/" + eventId));
    }

    @Test
    void getEventRejectsInvalidId() throws Exception {
        mvc.perform(get("/api/events/{id}", "abc")).andExpect(status().isBadRequest());

        verifyNoInteractions(catalogService);
    }

    @Test
    void listCategoriesIsPublic() throws Exception {
        when(catalogService.listCategories())
                .thenReturn(List.of(new EventCategoryResponse(categoryId, "Concert", 3)));

        mvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Concert"))
                .andExpect(jsonPath("$[0].eventCount").value(3));
    }

    @Test
    void writingToCatalogRequiresLogin() throws Exception {
        mvc.perform(post("/api/events")).andExpect(status().isUnauthorized());

        verifyNoInteractions(catalogService);
    }
}
