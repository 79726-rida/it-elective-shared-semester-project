package pl.vistula.eventfinder.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record SaveFavoriteRequest(
        @NotBlank @Size(max = 255) String externalEventId,
        @NotBlank @Size(max = 255) String name,
        Instant startsAt,
        Instant endsAt,
        @Size(max = 255) String venueName,
        @Size(max = 255) String city,
        @Size(max = 255) String categoryKey,
        @Size(max = 255) String categoryName,
        @Size(max = 2048) String imageUrl,
        Double latitude,
        Double longitude,
        Boolean isFree,
        @Size(max = 3) String currency,
        Long minPriceMinor,
        @Size(max = 1000) String notes
) {
}
