package pl.vistula.eventfinder.dto;

import java.util.List;

/**
 * Simplified, UI-ready view of an Eventer.im event, flattened out of the
 * much larger upstream payload.
 */
public record EventSummaryDto(
        String externalEventId,
        String name,
        String startsAt,
        String endsAt,
        String venueName,
        String city,
        String categoryKey,
        String categoryName,
        String imageUrl,
        Double latitude,
        Double longitude,
        Double distanceKm,
        Boolean isFree,
        String currency,
        Long minPriceMinor,
        List<String> tags,
        boolean alreadySaved
) {
}
