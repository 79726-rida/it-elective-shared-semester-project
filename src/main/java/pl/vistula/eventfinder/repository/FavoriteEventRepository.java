package pl.vistula.eventfinder.repository;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import pl.vistula.eventfinder.domain.FavoriteEvent;
import pl.vistula.eventfinder.dto.CategoryStats;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface FavoriteEventRepository extends JpaRepository<FavoriteEvent, Long> {

    @Query("""
            select f from FavoriteEvent f
            where f.owner.id = :ownerId
              and (:category = '' or f.categoryKey = :category)
              and (:upcomingOnly = false or coalesce(f.endsAt, f.startsAt) >= :now)
              and (:text = ''
                   or locate(:text, lower(f.name)) > 0
                   or locate(:text, lower(coalesce(f.notes, ''))) > 0
                   or locate(:text, lower(coalesce(f.venueName, ''))) > 0
                   or locate(:text, lower(coalesce(f.city, ''))) > 0)
            """)
    List<FavoriteEvent> search(Long ownerId, String text, String category, boolean upcomingOnly,
                               Instant now, Sort sort);

    @Query(nativeQuery = true, value = """
            SELECT COALESCE(category_name, 'Other')            AS "categoryName",
                   COUNT(*)                                    AS "total",
                   COUNT(*) FILTER (WHERE COALESCE(ends_at, starts_at) >= CURRENT_TIMESTAMP) AS "upcoming",
                   COUNT(*) FILTER (WHERE is_free)             AS "free",
                   CAST(100.0 * COUNT(*) / SUM(COUNT(*)) OVER () AS NUMERIC(5, 1)) AS "sharePercent"
            FROM favorite_events
            WHERE user_id = :ownerId
            GROUP BY COALESCE(category_name, 'Other')
            ORDER BY COUNT(*) DESC, COALESCE(category_name, 'Other')
            """)
    List<CategoryStats> statsByCategory(Long ownerId);

    Optional<FavoriteEvent> findByIdAndOwnerId(Long id, Long ownerId);

    boolean existsByOwnerIdAndExternalEventId(Long ownerId, String externalEventId);

    @Query("""
            select f.externalEventId from FavoriteEvent f
            where f.owner.id = :ownerId and f.externalEventId in :externalEventIds
            """)
    Set<String> findSavedEventIds(Long ownerId, Collection<String> externalEventIds);
}
