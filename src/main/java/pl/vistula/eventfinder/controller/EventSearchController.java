package pl.vistula.eventfinder.controller;

import pl.vistula.eventfinder.dto.EventSearchResultDto;
import pl.vistula.eventfinder.service.EventSearchService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Proxies event search to Eventer.im, e.g.:
 * GET /api/events/search?latitude=52.2297&longitude=21.0122&radiusKm=25&when=weekend&limit=20
 */
@RestController
public class EventSearchController {

    private final EventSearchService eventSearchService;

    public EventSearchController(EventSearchService eventSearchService) {
        this.eventSearchService = eventSearchService;
    }

    @GetMapping("/api/events/search")
    public EventSearchResultDto search(
            @RequestParam double latitude,
            @RequestParam double longitude,
            @RequestParam(defaultValue = "25") int radiusKm,
            @RequestParam(defaultValue = "weekend") String when,
            @RequestParam(defaultValue = "20") int limit,
            @RequestParam(required = false) String cursor
    ) {
        return eventSearchService.search(latitude, longitude, radiusKm, when, limit, cursor);
    }
}
