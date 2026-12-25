package pl.vistula.eventfinder.repository;

import pl.vistula.eventfinder.domain.FavoriteEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FavoriteEventRepository extends JpaRepository<FavoriteEvent, Long> {

    Optional<FavoriteEvent> findByExternalEventId(String externalEventId);

    boolean existsByExternalEventId(String externalEventId);
}
