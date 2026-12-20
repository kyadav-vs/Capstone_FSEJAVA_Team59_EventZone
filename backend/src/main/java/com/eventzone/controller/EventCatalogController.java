package com.eventzone.controller;

import com.eventzone.dto.EventCategoryResponse;
import com.eventzone.dto.EventDetailResponse;
import com.eventzone.dto.EventSummaryResponse;
import com.eventzone.service.EventCatalogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Public catalog: no login needed (see SecurityConfig). Event changes are in OrganiserEventController. */
@RestController
@RequestMapping("/api")
@Tag(name = "Public - Events")
public class EventCatalogController {

    private final EventCatalogService catalogService;

    public EventCatalogController(EventCatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/events")
    @Operation(summary = "Upcoming active events; filter by categoryId or search text, sort by date, price-low or price-high")
    public List<EventSummaryResponse> listEvents(@RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) String search, @RequestParam(required = false) String sort) {
        return catalogService.listEvents(categoryId, search, sort);
    }

    @GetMapping("/events/{id}")
    @Operation(summary = "One active event with its ticket categories and seats left")
    public EventDetailResponse getEvent(@PathVariable UUID id) {
        return catalogService.getEvent(id);
    }

    @GetMapping("/categories")
    @Operation(summary = "All event categories, each with how many events use it")
    public List<EventCategoryResponse> listCategories() {
        return catalogService.listCategories();
    }
}
