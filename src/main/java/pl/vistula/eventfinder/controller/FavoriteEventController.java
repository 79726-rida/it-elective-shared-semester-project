package pl.vistula.eventfinder.controller;

import pl.vistula.eventfinder.dto.FavoriteEventResponse;
import pl.vistula.eventfinder.dto.SaveFavoriteRequest;
import pl.vistula.eventfinder.dto.UpdateFavoriteRequest;
import pl.vistula.eventfinder.service.FavoriteEventService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * CRUD endpoints over the user's saved (favorite) events.
 */
@RestController
@RequestMapping("/api/favorites")
public class FavoriteEventController {

    private final FavoriteEventService favoriteEventService;

    public FavoriteEventController(FavoriteEventService favoriteEventService) {
        this.favoriteEventService = favoriteEventService;
    }

    @PostMapping
    public ResponseEntity<FavoriteEventResponse> create(@Valid @RequestBody SaveFavoriteRequest request) {
        var saved = favoriteEventService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(FavoriteEventResponse.from(saved));
    }

    @GetMapping
    public List<FavoriteEventResponse> findAll() {
        return favoriteEventService.findAll().stream().map(FavoriteEventResponse::from).toList();
    }

    @GetMapping("/{id}")
    public FavoriteEventResponse findById(@PathVariable Long id) {
        return FavoriteEventResponse.from(favoriteEventService.findById(id));
    }

    @PutMapping("/{id}")
    public FavoriteEventResponse update(@PathVariable Long id, @RequestBody UpdateFavoriteRequest request) {
        return FavoriteEventResponse.from(favoriteEventService.updateNotes(id, request.notes()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        favoriteEventService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
