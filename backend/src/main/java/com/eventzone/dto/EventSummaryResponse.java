package com.eventzone.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

/** One card in the public catalog (GET /api/events). minPrice/maxPrice are null when the event has no tickets yet. */
public record EventSummaryResponse(
        UUID id,
        String title,
        UUID categoryId,
        String categoryName,
        OffsetDateTime eventDate,
        String venue,
        String coverImageUrl,
        BigDecimal minPrice,
        BigDecimal maxPrice) {
}
