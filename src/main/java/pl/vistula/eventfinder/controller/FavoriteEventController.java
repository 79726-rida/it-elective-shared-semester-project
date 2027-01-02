package pl.vistula.eventfinder.controller;

import pl.vistula.eventfinder.dto.CategoryStats;
import pl.vistula.eventfinder.dto.FavoriteEventResponse;
import pl.vistula.eventfinder.dto.SaveFavoriteRequest;
import pl.vistula.eventfinder.dto.UpdateFavoriteRequest;
import pl.vistula.eventfinder.security.AppUserPrincipal;
import pl.vistula.eventfinder.service.CalendarExportService;
import pl.vistula.eventfinder.service.FavoriteEventService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@Tag(name = "Favorites", description = "Saved events of the logged-in user")
@RequestMapping("/api/favorites")
public class FavoriteEventController {

    private final FavoriteEventService favoriteEventService;
    private final CalendarExportService calendarExportService;

    public FavoriteEventController(FavoriteEventService favoriteEventService,
                                   CalendarExportService calendarExportService) {
        this.favoriteEventService = favoriteEventService;
        this.calendarExportService = calendarExportService;
    }

    @Operation(summary = "Save an event")
    @PostMapping
    public ResponseEntity<FavoriteEventResponse> create(@AuthenticationPrincipal AppUserPrincipal user,
                                                        @Valid @RequestBody SaveFavoriteRequest request) {
        var saved = favoriteEventService.create(user.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(FavoriteEventResponse.from(saved));
    }

    @Operation(summary = "List saved events, optionally filtered and sorted")
    @GetMapping
    public List<FavoriteEventResponse> search(
            @AuthenticationPrincipal AppUserPrincipal user,
            @RequestParam(defaultValue = "") @Size(max = 100) String q,
            @RequestParam(defaultValue = "") String category,
            @RequestParam(defaultValue = "false") boolean upcomingOnly,
            @RequestParam(defaultValue = "date")
            @Pattern(regexp = "date|saved|name", message = "must be one of: date, saved, name") String sort
    ) {
        return favoriteEventService.search(user.getId(), q, category, upcomingOnly, sort).stream()
                .map(FavoriteEventResponse::from)
                .toList();
    }

    @Operation(summary = "Number and share of saved events per category")
    @GetMapping("/stats")
    public List<CategoryStats> stats(@AuthenticationPrincipal AppUserPrincipal user) {
        return favoriteEventService.statsByCategory(user.getId());
    }

    @Operation(summary = "Get one saved event")
    @GetMapping("/{id}")
    public FavoriteEventResponse findById(@AuthenticationPrincipal AppUserPrincipal user, @PathVariable Long id) {
        return FavoriteEventResponse.from(favoriteEventService.findById(user.getId(), id));
    }

    @Operation(summary = "Download one saved event as a calendar (.ics) file")
    @GetMapping(value = "/{id}/calendar", produces = "text/calendar;charset=UTF-8")
    public ResponseEntity<String> calendar(@AuthenticationPrincipal AppUserPrincipal user, @PathVariable Long id) {
        String calendar = calendarExportService.toCalendar(favoriteEventService.findById(user.getId(), id));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"event-" + id + ".ics\"")
                .body(calendar);
    }

    @Operation(summary = "Change the note")
    @PutMapping("/{id}")
    public FavoriteEventResponse update(@AuthenticationPrincipal AppUserPrincipal user, @PathVariable Long id,
                                        @Valid @RequestBody UpdateFavoriteRequest request) {
        return FavoriteEventResponse.from(favoriteEventService.updateNotes(user.getId(), id, request.notes()));
    }

    @Operation(summary = "Remove a saved event")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal AppUserPrincipal user, @PathVariable Long id) {
        favoriteEventService.delete(user.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
