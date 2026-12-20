package com.eventzone.repository;

import com.eventzone.entity.TicketCategory;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TicketCategoryRepository extends JpaRepository<TicketCategory, UUID> {

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select category from TicketCategory category where category.id = :id")
	Optional<TicketCategory> findForUpdate(UUID id);

	List<TicketCategory> findByEventIdOrderByPriceAsc(UUID eventId);

	List<TicketCategory> findByEventIdInOrderByPriceAsc(Collection<UUID> eventIds);

	boolean existsByEventIdAndNameIgnoreCase(UUID eventId, String name);

	boolean existsByEventIdAndNameIgnoreCaseAndIdNot(UUID eventId, String name, UUID id);

	/**
	 * Loads the row with a database lock (SELECT ... FOR UPDATE) so seat counts
	 * cannot change under us. Use this whenever availableSeats is changed (booking,
	 * cancel, organiser edit).
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select t from TicketCategory t join fetch t.event where t.id = :id")
	Optional<TicketCategory> findByIdForUpdate(@Param("id") UUID id);
}
