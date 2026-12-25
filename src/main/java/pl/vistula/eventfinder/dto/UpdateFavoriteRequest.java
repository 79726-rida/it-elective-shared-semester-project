package pl.vistula.eventfinder.dto;

import jakarta.validation.constraints.Size;

public record UpdateFavoriteRequest(@Size(max = 1000) String notes) {
}
