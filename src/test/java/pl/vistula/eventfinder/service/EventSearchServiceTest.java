package pl.vistula.eventfinder.service;

import pl.vistula.eventfinder.dto.EventSearchResultDto;
import pl.vistula.eventfinder.external.eventer.EventerApiClient;
import pl.vistula.eventfinder.external.eventer.EventerRawDtos.*;
import pl.vistula.eventfinder.repository.FavoriteEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EventSearchServiceTest {

    /**
     * A plain subclass stub rather than a Mockito mock: EventerApiClient is a
     * concrete class, and mocking concrete classes needs a bytecode-rewriting
     * mock maker whose JDK support can lag behind very new Java releases.
     * Overriding the one method we call sidesteps that entirely.
     */
    private static class StubEventerApiClient extends EventerApiClient {
        private final EventerSearchResponse response;

        StubEventerApiClient(EventerSearchResponse response) {
            super("https://eventer.im/v1", 2000, 2000);
            this.response = response;
        }

        @Override
        public EventerSearchResponse searchEvents(double latitude, double longitude, int radiusKm,
                                                    String when, int limit, String cursor) {
            return response;
        }
    }

    private FavoriteEventRepository favoriteEventRepository;

    @BeforeEach
    void setUp() {
        favoriteEventRepository = mock(FavoriteEventRepository.class);
    }

    @Test
    void mapsRawEventsToSummaryDtosAndFlagsSavedOnes() {
        EventerEventRaw raw = new EventerEventRaw(
                "evt-123",
                "Jazz Night",
                "2026-05-01T18:00:00.000Z",
                "2026-05-01T22:00:00.000Z",
                new Place(52.23, 21.01, "Blue Note, Warszawa", "Warszawa", "PL"),
                1.2,
                new Category("cat-1", "music-jazz", Map.of("en", "Jazz", "pl", "Jazz")),
                new Venue("v-1", "blue-note", "Blue Note", "Warszawa"),
                List.of("jazz", "live music"),
                false,
                5000L,
                "PLN",
                List.of(
                        new CoverVariant("image", "image-320x320-inside-webp", "https://img/small.webp"),
                        new CoverVariant("image", "image-480x480-inside-webp", "https://img/medium.webp")
                )
        );
        EventerSearchResponse response = new EventerSearchResponse(true,
                new EventerData(new EventerPage(List.of(raw), "cursor-2"), 1));

        when(favoriteEventRepository.existsByExternalEventId("evt-123")).thenReturn(true);
        EventSearchService service = new EventSearchService(new StubEventerApiClient(response), favoriteEventRepository);

        EventSearchResultDto result = service.search(52.2297, 21.0122, 25, "weekend", 20, null);

        assertThat(result.events()).hasSize(1);
        assertThat(result.nextCursor()).isEqualTo("cursor-2");
        assertThat(result.total()).isEqualTo(1);

        var summary = result.events().get(0);
        assertThat(summary.externalEventId()).isEqualTo("evt-123");
        assertThat(summary.categoryName()).isEqualTo("Jazz");
        assertThat(summary.venueName()).isEqualTo("Blue Note");
        assertThat(summary.city()).isEqualTo("Warszawa");
        assertThat(summary.imageUrl()).isEqualTo("https://img/medium.webp");
        assertThat(summary.alreadySaved()).isTrue();
    }

    @Test
    void returnsEmptyResultWhenUpstreamPageIsMissing() {
        EventSearchService service = new EventSearchService(
                new StubEventerApiClient(new EventerSearchResponse(true, null)), favoriteEventRepository);

        EventSearchResultDto result = service.search(0, 0, 10, "today", 10, null);

        assertThat(result.events()).isEmpty();
        assertThat(result.total()).isZero();
    }
}
