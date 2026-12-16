package com.eventzone.repository;

import com.eventzone.entity.Event;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface EventRepository extends JpaRepository<Event, UUID> {

    /** Organiser dashboard: the organiser's own events, soonest first, with their category loaded. */
    @Query("select e from Event e join fetch e.category where e.organiser.id = :organiserId order by e.eventDate")
    List<Event> findByOrganiserWithCategory(@Param("organiserId") UUID organiserId);
}
