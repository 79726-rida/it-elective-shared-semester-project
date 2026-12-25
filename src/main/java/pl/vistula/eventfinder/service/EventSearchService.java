package pl.vistula.eventfinder.service;

import pl.vistula.eventfinder.dto.EventSearchResultDto;
import pl.vistula.eventfinder.dto.EventSummaryDto;
import pl.vistula.eventfinder.external.eventer.EventerApiClient;
import pl.vistula.eventfinder.external.eventer.EventerRawDtos.CoverVariant;
import pl.vistula.eventfinder.external.eventer.EventerRawDtos.EventerEventRaw;
import pl.vistula.eventfinder.external.eventer.EventerRawDtos.EventerSearchResponse;
import pl.vistula.eventfinder.repository.FavoriteEventRepository;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Searches events via {@link EventerApiClient} and maps the raw upstream
 * payload into the flat {@link EventSummaryDto} shape the frontend consumes,
 * flagging events the user has already saved as favorites.
 */
@Service
public class EventSearchService {

    private static final List<String> PREFERRED_IMAGE_KEYS = List.of(
            "image-480x480-inside-webp", "image-320x320-inside-webp", "compressed-image"
    );

    private final EventerApiClient eventerApiClient;
    private final FavoriteEventRepository favoriteEventRepository;

    public EventSearchService(EventerApiClient eventerApiClient, FavoriteEventRepository favoriteEventRepository) {
        this.eventerApiClient = eventerApiClient;
        this.favoriteEventRepository = favoriteEventRepository;
    }

    public EventSearchResultDto search(double latitude, double longitude, int radiusKm,
                                        String when, int limit, String cursor) {
        EventerSearchResponse response = eventerApiClient.searchEvents(latitude, longitude, radiusKm, when, limit, cursor);

        if (response == null || response.data() == null || response.data().page() == null) {
            return new EventSearchResultDto(Collections.emptyList(), null, 0);
        }

        List<EventSummaryDto> events = response.data().page().items().stream()
                .map(this::toSummary)
                .toList();

        return new EventSearchResultDto(events, response.data().page().nextCursor(), response.data().total());
    }

    private EventSummaryDto toSummary(EventerEventRaw raw) {
        String categoryKey = raw.category() != null ? raw.category().key() : null;
        String categoryName = raw.category() != null && raw.category().names() != null
                ? raw.category().names().getOrDefault("en", raw.category().names().values().stream().findFirst().orElse(null))
                : null;

        String city = raw.place() != null ? raw.place().city() : null;
        Double latitude = raw.place() != null ? raw.place().latitude() : null;
        Double longitude = raw.place() != null ? raw.place().longitude() : null;
        String venueName = raw.venue() != null ? raw.venue().title() : null;

        boolean alreadySaved = favoriteEventRepository.existsByExternalEventId(raw.id());

        return new EventSummaryDto(
                raw.id(),
                raw.name(),
                raw.startsAt(),
                raw.endsAt(),
                venueName,
                city,
                categoryKey,
                categoryName,
                pickImage(raw.coverVariants()),
                latitude,
                longitude,
                raw.distanceKm(),
                raw.isFree(),
                raw.currency(),
                raw.minPriceMinor(),
                raw.tags(),
                alreadySaved
        );
    }

    private String pickImage(List<CoverVariant> variants) {
        if (variants == null || variants.isEmpty()) {
            return null;
        }
        for (String key : PREFERRED_IMAGE_KEYS) {
            Optional<CoverVariant> match = variants.stream().filter(v -> key.equals(v.key())).findFirst();
            if (match.isPresent()) {
                return match.get().url();
            }
        }
        return variants.get(0).url();
    }
}
