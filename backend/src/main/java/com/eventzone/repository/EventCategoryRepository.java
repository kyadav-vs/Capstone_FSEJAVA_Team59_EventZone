package com.eventzone.repository;

import com.eventzone.entity.EventCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface EventCategoryRepository extends JpaRepository<EventCategory, UUID> {

    /** Admin: is this name already used (case ignored)? */
    boolean existsByNameIgnoreCase(String name);

    /** Admin rename: is this name used by a different category? */
    boolean existsByNameIgnoreCaseAndIdNot(String name, UUID id);
}
