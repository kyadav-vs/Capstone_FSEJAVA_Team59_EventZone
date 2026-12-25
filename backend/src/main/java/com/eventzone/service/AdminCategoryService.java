package com.eventzone.service;

import com.eventzone.dto.CategoryRequest;
import com.eventzone.dto.EventCategoryResponse;
import com.eventzone.entity.EventCategory;
import com.eventzone.error.ApiException;
import com.eventzone.repository.EventCategoryRepository;
import com.eventzone.repository.EventRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Admin: create, rename and delete event categories.
 * (Listing categories is public and lives in EventCatalogService.)
 */
@Service
@Transactional
public class AdminCategoryService {

    private final EventCategoryRepository categoryRepository;
    private final EventRepository eventRepository;

    public AdminCategoryService(EventCategoryRepository categoryRepository, EventRepository eventRepository) {
        this.categoryRepository = categoryRepository;
        this.eventRepository = eventRepository;
    }

    public EventCategoryResponse create(CategoryRequest request) {
        String name = request.name().strip();
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw nameTaken(name);
        }
        EventCategory category = new EventCategory();
        category.setName(name);
        EventCategory saved = categoryRepository.saveAndFlush(category);
        return new EventCategoryResponse(saved.getId(), saved.getName(), 0);
    }

    public EventCategoryResponse update(UUID id, CategoryRequest request) {
        EventCategory category = getCategory(id);
        String name = request.name().strip();
        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw nameTaken(name);
        }
        category.setName(name);
        return new EventCategoryResponse(category.getId(), category.getName(), eventRepository.countByCategoryId(id));
    }

    public void delete(UUID id) {
        EventCategory category = getCategory(id);
        if (eventRepository.existsByCategoryId(id)) {
            throw new ApiException(HttpStatus.CONFLICT, "CATEGORY_IN_USE",
                    "This category is used by one or more events and cannot be deleted.");
        }
        categoryRepository.delete(category);
    }

    private EventCategory getCategory(UUID id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CATEGORY_NOT_FOUND", "Category was not found."));
    }

    private static ApiException nameTaken(String name) {
        return new ApiException(HttpStatus.CONFLICT, "CATEGORY_NAME_TAKEN",
                "A category named '" + name + "' already exists.");
    }
}
