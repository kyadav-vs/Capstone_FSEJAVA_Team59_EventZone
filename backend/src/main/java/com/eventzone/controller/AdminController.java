package com.eventzone.controller;

import com.eventzone.dto.ActiveRequest;
import com.eventzone.dto.AdminEventResponse;
import com.eventzone.dto.AdminStatsResponse;
import com.eventzone.dto.AdminUserResponse;
import com.eventzone.service.AdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Admin panel APIs. Every endpoint here is ADMIN only. */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/stats")
    @Operation(summary = "Dashboard numbers: events, active events, categories, confirmed bookings, users")
    public AdminStatsResponse stats() {
        return adminService.getStats();
    }

    @GetMapping("/events")
    @Operation(summary = "Every event (active or not), soonest first, with organiser name and booking totals")
    public List<AdminEventResponse> listEvents() {
        return adminService.listAllEvents();
    }

    @PutMapping("/events/{id}/active")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Activate (true) or deactivate (false) an event; inactive events are hidden from the catalog")
    public void setEventActive(@PathVariable UUID id, @Valid @RequestBody ActiveRequest request) {
        adminService.setEventActive(id, request.active());
    }

    @GetMapping("/users")
    @Operation(summary = "All users, sorted by name")
    public List<AdminUserResponse> listUsers() {
        return adminService.listUsers();
    }

    @PutMapping("/users/{id}/role")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Promote an attendee to organiser (takes effect at their next login)")
    public void promoteToOrganiser(@PathVariable UUID id) {
        adminService.promoteToOrganiser(id);
    }

    @PutMapping("/users/{id}/active")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Activate (true) or deactivate (false) a user; deactivated users cannot log in")
    public void setUserActive(@PathVariable UUID id, @Valid @RequestBody ActiveRequest request) {
        adminService.setUserActive(id, request.active());
    }
}
