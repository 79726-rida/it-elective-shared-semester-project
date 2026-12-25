package pl.vistula.eventfinder.dto;

import jakarta.validation.constraints.NotBlank;

public record SaveFavoriteRequest(
        @NotBlank String externalEventId,
        @NotBlank String name,
        String startsAt,
        String endsAt,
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
        String notes
) {
}
