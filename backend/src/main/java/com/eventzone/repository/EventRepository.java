package com.eventzone.repository;

import com.eventzone.entity.Event;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EventRepository extends JpaRepository<Event, UUID> {

    /** Organiser dashboard: the organiser's own events, soonest first, with their category loaded. */
    @Query("select e from Event e join fetch e.category where e.organiser.id = :organiserId order by e.eventDate")
    List<Event> findByOrganiserWithCategory(@Param("organiserId") UUID organiserId);

    /**
     * Public catalog: active events after {@code now}, soonest first. categoryId and search are optional (null = any);
     * search matches title or venue, case ignored.
     */
    @Query("""
            select e from Event e join fetch e.category c
            where e.active = true and e.eventDate > :now
              and (:categoryId is null or c.id = :categoryId)
              and (:search is null or lower(e.title) like :search or lower(e.venue) like :search)
            order by e.eventDate
            """)
    List<Event> findPublicEvents(@Param("now") OffsetDateTime now, @Param("categoryId") UUID categoryId,
            @Param("search") String search);

    /** Public event detail: only active events, with category and organiser loaded. */
    @Query("select e from Event e join fetch e.category join fetch e.organiser where e.id = :id and e.active = true")
    Optional<Event> findPublicById(@Param("id") UUID id);

    /** Number of events per category id, as [categoryId, count] rows. */
    @Query("select e.category.id, count(e) from Event e group by e.category.id")
    List<Object[]> countPerCategory();

    // ---------- Admin ----------

    /** Admin: every event (active or not), soonest first, with category and organiser loaded. */
    @Query("select e from Event e join fetch e.category join fetch e.organiser order by e.eventDate")
    List<Event> findAllForAdmin();

    /** Admin: blocks deleting a category that events still use. */
    boolean existsByCategoryId(UUID categoryId);

    /** Admin: number of events using a category. */
    long countByCategoryId(UUID categoryId);

    /** Admin dashboard: number of active events. */
    long countByActiveTrue();
}
