package pl.vistula.eventfinder.service;

import pl.vistula.eventfinder.domain.FavoriteEvent;
import pl.vistula.eventfinder.dto.CategoryStats;
import pl.vistula.eventfinder.dto.SaveFavoriteRequest;
import pl.vistula.eventfinder.exception.DuplicateFavoriteException;
import pl.vistula.eventfinder.exception.ResourceNotFoundException;
import pl.vistula.eventfinder.repository.AppUserRepository;
import pl.vistula.eventfinder.repository.FavoriteEventRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class FavoriteEventService {

    private final FavoriteEventRepository repository;
    private final AppUserRepository userRepository;

    public FavoriteEventService(FavoriteEventRepository repository, AppUserRepository userRepository) {
        this.repository = repository;
        this.userRepository = userRepository;
    }

    public FavoriteEvent create(Long ownerId, SaveFavoriteRequest request) {
        if (repository.existsByOwnerIdAndExternalEventId(ownerId, request.externalEventId())) {
            throw new DuplicateFavoriteException(
                    "Event " + request.externalEventId() + " is already saved as a favorite");
        }
        FavoriteEvent favorite = new FavoriteEvent(
                userRepository.getReferenceById(ownerId),
                request.externalEventId(),
                request.name(),
                request.startsAt(),
                request.endsAt(),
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
    public List<FavoriteEvent> search(Long ownerId, String text, String category, boolean upcomingOnly, String sort) {
        Sort order = switch (sort) {
            case "name" -> Sort.by("name", "id");
            case "saved" -> Sort.by(Sort.Direction.DESC, "savedAt", "id");
            default -> Sort.by("startsAt", "id");
        };
        return repository.search(ownerId, text.trim().toLowerCase(Locale.ROOT), category, upcomingOnly,
                Instant.now(), order);
    }

    @Transactional(readOnly = true)
    public List<CategoryStats> statsByCategory(Long ownerId) {
        return repository.statsByCategory(ownerId);
    }

    @Transactional(readOnly = true)
    public FavoriteEvent findById(Long ownerId, Long id) {
        return repository.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Favorite event not found: " + id));
    }

    public FavoriteEvent updateNotes(Long ownerId, Long id, String notes) {
        FavoriteEvent favorite = findById(ownerId, id);
        favorite.setNotes(notes);
        return repository.save(favorite);
    }

    public void delete(Long ownerId, Long id) {
        repository.delete(findById(ownerId, id));
    }
}
