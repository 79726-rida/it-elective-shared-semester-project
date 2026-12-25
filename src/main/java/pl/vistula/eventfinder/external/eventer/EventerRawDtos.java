package pl.vistula.eventfinder.external.eventer;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;
import java.util.Map;

/**
 * Raw response shapes returned by the Eventer.im explore/events endpoint.
 * Only the fields EventFinder actually uses are declared; everything else
 * is ignored by Jackson.
 */
public final class EventerRawDtos {

    private EventerRawDtos() {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EventerSearchResponse(boolean success, EventerData data) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EventerData(EventerPage page, long total) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EventerPage(List<EventerEventRaw> items, String nextCursor) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EventerEventRaw(
            String id,
            String name,
            String startsAt,
            String endsAt,
            Place place,
            Double distanceKm,
            Category category,
            Venue venue,
            List<String> tags,
            Boolean isFree,
            Long minPriceMinor,
            String currency,
            List<CoverVariant> coverVariants
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Place(Double latitude, Double longitude, String label, String city, String countryCode) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Category(String id, String key, Map<String, String> names) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Venue(String id, String slug, String title, String subtitle) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CoverVariant(String type, String key, String url) {
    }
}
