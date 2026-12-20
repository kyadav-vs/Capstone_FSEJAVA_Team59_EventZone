package com.eventzone.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** Public event page (GET /api/events/{id}). */
public record EventDetailResponse(
        UUID id,
        String title,
        String description,
        OffsetDateTime eventDate,
        String venue,
        String coverImageUrl,
        UUID categoryId,
        String categoryName,
        String organiserName,
        List<PublicTicketCategoryResponse> ticketCategories) {
}
