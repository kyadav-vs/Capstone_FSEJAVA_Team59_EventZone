package com.eventzone.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** An event in the organiser dashboard, with its ticket categories and booking totals. */
public record OrganiserEventResponse(
        UUID id,
        String title,
        String description,
        OffsetDateTime eventDate,
        String venue,
        String coverImageUrl,
        UUID categoryId,
        String categoryName,
        boolean active,
        OffsetDateTime createdAt,
        List<TicketCategoryResponse> ticketCategories) {
}
