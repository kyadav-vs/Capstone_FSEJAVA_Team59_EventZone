package com.eventzone.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** GET /api/admin/events: an event as the organiser sees it, plus who owns it. */
public record AdminEventResponse(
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
        List<TicketCategoryResponse> ticketCategories,
        String organiserName) {
}
