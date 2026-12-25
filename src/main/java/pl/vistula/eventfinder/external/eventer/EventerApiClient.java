package pl.vistula.eventfinder.external.eventer;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

import pl.vistula.eventfinder.external.eventer.EventerRawDtos.EventerSearchResponse;

/**
 * Thin client around the public Eventer.im "explore events" search endpoint.
 * Example of the upstream call this wraps:
 * curl "https://eventer.im/v1/explore/events?latitude=52.2297&longitude=21.0122&radiusKm=25&when=weekend&limit=20"
 */
@Component
public class EventerApiClient {

    private final RestClient restClient;

    public EventerApiClient(@Value("${eventer.base-url}") String baseUrl,
                             @Value("${eventer.connect-timeout-ms}") int connectTimeoutMs,
                             @Value("${eventer.read-timeout-ms}") int readTimeoutMs) {
        var requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(connectTimeoutMs);
        requestFactory.setReadTimeout(readTimeoutMs);
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    public EventerSearchResponse searchEvents(double latitude, double longitude, int radiusKm,
                                               String when, int limit, String cursor) {
        try {
            return restClient.get()
                    .uri(uriBuilder -> {
                        UriComponentsBuilder builder = UriComponentsBuilder.fromUri(uriBuilder.build())
                                .path("/explore/events")
                                .queryParam("latitude", latitude)
                                .queryParam("longitude", longitude)
                                .queryParam("radiusKm", radiusKm)
                                .queryParam("when", when)
                                .queryParam("limit", limit);
                        if (cursor != null && !cursor.isBlank()) {
                            builder.queryParam("cursor", cursor);
                        }
                        return builder.build().toUri();
                    })
                    .retrieve()
                    .body(EventerSearchResponse.class);
        } catch (RestClientException ex) {
            throw new EventerApiException("Failed to fetch events from Eventer.im", ex);
        }
    }
}
