package pl.vistula.eventfinder.dto;

import pl.vistula.eventfinder.domain.FavoriteEvent;

import java.time.Instant;

public record FavoriteEventResponse(
        Long id,
        String externalEventId,
        String name,
        Instant startsAt,
        Instant endsAt,
        String venueName,
        String city,
        String categoryKey,
        String categoryName,
        String imageUrl,
        Double latitude,
        Double longitude,
        Boolean isFree,
        String currency,
        Long minPriceMinor,
        String notes,
        Instant savedAt
) {
    public static FavoriteEventResponse from(FavoriteEvent entity) {
        return new FavoriteEventResponse(
                entity.getId(),
                entity.getExternalEventId(),
                entity.getName(),
                entity.getStartsAt(),
                entity.getEndsAt(),
                entity.getVenueName(),
                entity.getCity(),
                entity.getCategoryKey(),
                entity.getCategoryName(),
                entity.getImageUrl(),
                entity.getLatitude(),
                entity.getLongitude(),
                entity.getIsFree(),
                entity.getCurrency(),
                entity.getMinPriceMinor(),
                entity.getNotes(),
                entity.getSavedAt()
        );
    }
}
