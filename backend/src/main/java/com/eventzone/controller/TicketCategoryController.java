package com.eventzone.controller;

import com.eventzone.constants.UserRole;
import com.eventzone.dto.TicketCategoryRequest;
import com.eventzone.dto.TicketCategoryResponse;
import com.eventzone.security.CurrentUserService;
import com.eventzone.service.TicketCategoryService;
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

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@Tag(name = "Organiser - Ticket categories")
public class TicketCategoryController {

    private final TicketCategoryService ticketCategoryService;
    private final CurrentUserService currentUser;

    public TicketCategoryController(TicketCategoryService ticketCategoryService, CurrentUserService currentUser) {
        this.ticketCategoryService = ticketCategoryService;
        this.currentUser = currentUser;
    }

    @GetMapping("/organiser/events/{eventId}/ticket-categories")
    @Operation(summary = "Ticket categories of my event with booking totals (organiser)")
    public List<TicketCategoryResponse> list(@PathVariable UUID eventId) {
        return ticketCategoryService.listForEvent(eventId, currentUser.requireRole(UserRole.ORGANISER));
    }

    @PostMapping("/events/{eventId}/ticket-categories")
    @Operation(summary = "Add a ticket category to my event (organiser)")
    public ResponseEntity<TicketCategoryResponse> create(@PathVariable UUID eventId,
                                                         @Valid @RequestBody TicketCategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ticketCategoryService.create(eventId, request, currentUser.requireRole(UserRole.ORGANISER)));
    }

    @PutMapping("/ticket-categories/{id}")
    @Operation(summary = "Edit a ticket category of my event (organiser)")
    public TicketCategoryResponse update(@PathVariable UUID id, @Valid @RequestBody TicketCategoryRequest request) {
        return ticketCategoryService.update(id, request, currentUser.requireRole(UserRole.ORGANISER));
    }

    @DeleteMapping("/ticket-categories/{id}")
    @Operation(summary = "Delete a ticket category that has no bookings (organiser)")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        ticketCategoryService.delete(id, currentUser.requireRole(UserRole.ORGANISER));
        return ResponseEntity.noContent().build();
    }
}
