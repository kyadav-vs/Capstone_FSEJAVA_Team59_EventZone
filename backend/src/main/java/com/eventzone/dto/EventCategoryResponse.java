package com.eventzone.dto;

import java.util.UUID;

/** GET /api/categories: a category and how many events use it. */
public record EventCategoryResponse(UUID id, String name, long eventCount) {
}
