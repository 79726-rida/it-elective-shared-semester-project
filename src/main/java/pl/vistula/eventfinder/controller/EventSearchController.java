package pl.vistula.eventfinder.controller;

import pl.vistula.eventfinder.dto.EventSearchResultDto;
import pl.vistula.eventfinder.security.AppUserPrincipal;
import pl.vistula.eventfinder.service.EventSearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Events", description = "Public event search, backed by Eventer.im")
public class EventSearchController {

    private final EventSearchService eventSearchService;

    public EventSearchController(EventSearchService eventSearchService) {
        this.eventSearchService = eventSearchService;
    }

    @Operation(summary = "Search events near a point; pass nextCursor back as cursor for the next page")
    @GetMapping("/api/events/search")
    public EventSearchResultDto search(
            @AuthenticationPrincipal AppUserPrincipal user,
            @RequestParam @DecimalMin("-90") @DecimalMax("90") double latitude,
            @RequestParam @DecimalMin("-180") @DecimalMax("180") double longitude,
            @RequestParam(defaultValue = "25") @Min(1) @Max(200) int radiusKm,
            @RequestParam(defaultValue = "weekend")
            @Pattern(regexp = "today|tomorrow|weekend|week",
                    message = "must be one of: today, tomorrow, weekend, week") String when,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int limit,
            @RequestParam(required = false) String cursor
    ) {
        Long userId = user == null ? null : user.getId();
        return eventSearchService.search(userId, latitude, longitude, radiusKm, when, limit, cursor);
    }
}
