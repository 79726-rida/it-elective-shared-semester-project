package pl.vistula.eventfinder.external.eventer;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import pl.vistula.eventfinder.external.eventer.EventerRawDtos.EventerSearchResponse;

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

    @Cacheable(cacheNames = "eventer-search", sync = true)
    public EventerSearchResponse searchEvents(double latitude, double longitude, int radiusKm,
                                               String when, int limit, String cursor) {
        try {
            return restClient.get()
                    .uri(uriBuilder -> {
                        uriBuilder.path("/explore/events")
                                .queryParam("latitude", latitude)
                                .queryParam("longitude", longitude)
                                .queryParam("radiusKm", radiusKm)
                                .queryParam("when", when)
                                .queryParam("limit", limit);
                        if (cursor == null || cursor.isBlank()) {
                            return uriBuilder.build();
                        }
                        return uriBuilder.queryParam("cursor", "{cursor}").build(cursor);
                    })
                    .retrieve()
                    .body(EventerSearchResponse.class);
        } catch (RestClientException ex) {
            throw new EventerApiException("Failed to fetch events from Eventer.im", ex);
        }
    }
}
