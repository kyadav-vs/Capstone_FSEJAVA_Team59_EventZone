package com.eventzone.controller;

import com.eventzone.constants.UserRole;
import com.eventzone.dto.EventRequest;
import com.eventzone.dto.OrganiserEventResponse;
import com.eventzone.security.CurrentUserService;
import com.eventzone.service.OrganiserEventService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;
import java.util.UUID;

/**
 * Organiser event management. The public catalog (GET /api/events, GET /api/events/{id}) lives in
 * its own controller.
 */
@RestController
@RequestMapping("/api")
@Tag(name = "Organiser - Events")
public class OrganiserEventController {

    private final OrganiserEventService eventService;
    private final CurrentUserService currentUser;

    public OrganiserEventController(OrganiserEventService eventService, CurrentUserService currentUser) {
        this.eventService = eventService;
        this.currentUser = currentUser;
    }

    @GetMapping("/organiser/events")
    @Operation(summary = "My events with ticket categories and booking totals (organiser dashboard)")
    public List<OrganiserEventResponse> myEvents() {
        return eventService.listMyEvents(currentUser.requireRole(UserRole.ORGANISER));
    }

    @GetMapping("/organiser/events/{id}")
    @Operation(summary = "One of my events, for the edit form (organiser owner or admin)")
    public OrganiserEventResponse myEvent(@PathVariable UUID id) {
        return eventService.getMyEvent(id, currentUser.requireRole(UserRole.ORGANISER, UserRole.ADMIN));
    }

    @PostMapping("/events")
    @Operation(summary = "Create an event (organiser)")
    public ResponseEntity<OrganiserEventResponse> create(@Valid @RequestBody EventRequest request) {
        OrganiserEventResponse created = eventService.create(request, currentUser.requireRole(UserRole.ORGANISER));
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentContextPath()
                        .path("/api/events/{id}").buildAndExpand(created.id()).toUri())
                .body(created);
    }

    @PutMapping("/events/{id}")
    @Operation(summary = "Edit an event (organiser owner or admin)")
    public OrganiserEventResponse update(@PathVariable UUID id, @Valid @RequestBody EventRequest request) {
        return eventService.update(id, request, currentUser.requireRole(UserRole.ORGANISER, UserRole.ADMIN));
    }

    @DeleteMapping("/events/{id}")
    @Operation(summary = "Delete an event that has no bookings (organiser owner or admin)")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        eventService.delete(id, currentUser.requireRole(UserRole.ORGANISER, UserRole.ADMIN));
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
