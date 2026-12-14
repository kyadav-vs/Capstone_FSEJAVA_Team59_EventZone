package com.eventzone.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import com.eventzone.entity.TicketCategory;

import java.util.Optional;
import java.util.UUID;

public interface TicketCategoryRepository extends JpaRepository<TicketCategory, UUID> {
	
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select category from TicketCategory category where category.id = :id")
    Optional<TicketCategory> findForUpdate(UUID id);
}
