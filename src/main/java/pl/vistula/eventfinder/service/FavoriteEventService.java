package pl.vistula.eventfinder.service;

import pl.vistula.eventfinder.domain.FavoriteEvent;
import pl.vistula.eventfinder.dto.SaveFavoriteRequest;
import pl.vistula.eventfinder.exception.DuplicateFavoriteException;
import pl.vistula.eventfinder.exception.ResourceNotFoundException;
import pl.vistula.eventfinder.repository.FavoriteEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * CRUD operations for a user's saved (favorite) events, backed by
 * {@link FavoriteEventRepository}.
 */
@Service
@Transactional
public class FavoriteEventService {

    private final FavoriteEventRepository repository;

    public FavoriteEventService(FavoriteEventRepository repository) {
        this.repository = repository;
    }

    public FavoriteEvent create(SaveFavoriteRequest request) {
        if (repository.existsByExternalEventId(request.externalEventId())) {
            throw new DuplicateFavoriteException(
                    "Event " + request.externalEventId() + " is already saved as a favorite");
        }
        FavoriteEvent favorite = new FavoriteEvent(
                request.externalEventId(),
                request.name(),
                parseInstant(request.startsAt()),
                parseInstant(request.endsAt()),
                request.venueName(),
                request.city(),
                request.categoryKey(),
                request.categoryName(),
                request.imageUrl(),
                request.latitude(),
                request.longitude(),
                request.isFree(),
                request.currency(),
                request.minPriceMinor(),
                request.notes()
        );
        return repository.save(favorite);
    }

    @Transactional(readOnly = true)
    public List<FavoriteEvent> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public FavoriteEvent findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Favorite event not found: " + id));
    }

    public FavoriteEvent updateNotes(Long id, String notes) {
        FavoriteEvent favorite = findById(id);
        favorite.setNotes(notes);
        return repository.save(favorite);
    }

    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new ResourceNotFoundException("Favorite event not found: " + id);
        }
        repository.deleteById(id);
    }

    private Instant parseInstant(String value) {
        return value == null || value.isBlank() ? null : Instant.parse(value);
    }
}
