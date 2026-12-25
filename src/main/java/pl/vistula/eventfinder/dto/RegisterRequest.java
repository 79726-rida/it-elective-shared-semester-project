package pl.vistula.eventfinder.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotNull @Pattern(regexp = "[A-Za-z0-9_.-]{3,30}",
                message = "must be 3-30 letters, digits, dots, dashes or underscores") String username,
        @NotNull @Size(min = 8, max = 72, message = "must be 8-72 characters long") String password
) {
}
