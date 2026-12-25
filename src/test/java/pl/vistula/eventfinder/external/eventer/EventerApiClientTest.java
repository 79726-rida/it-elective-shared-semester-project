package pl.vistula.eventfinder.external.eventer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import pl.vistula.eventfinder.support.StubEventerServer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class EventerApiClientTest {

    private static final StubEventerServer EVENTER = new StubEventerServer();

    @Autowired
    private EventerApiClient client;

    @Autowired
    private CacheManager cacheManager;

    @DynamicPropertySource
    static void useStubServer(DynamicPropertyRegistry registry) {
        registry.add("eventer.base-url", EVENTER::baseUrl);
    }

    @BeforeEach
    void reset() {
        EVENTER.reset();
        cacheManager.getCache("eventer-search").clear();
    }

    @Test
    void repeatedSearchIsServedFromTheCache() {
        var first = client.searchEvents(52.2, 21.0, 25, "week", 20, null);
        var second = client.searchEvents(52.2, 21.0, 25, "week", 20, null);

        assertThat(second).isEqualTo(first);
        assertThat(EVENTER.rawQueries()).hasSize(1);
    }

    @Test
    void aDifferentSearchCallsTheApiAgain() {
        client.searchEvents(52.2, 21.0, 25, "week", 20, null);
        client.searchEvents(52.2, 21.0, 50, "week", 20, null);

        assertThat(EVENTER.rawQueries()).hasSize(2);
    }

    @Test
    void encodesSpecialCharactersInTheCursor() {
        client.searchEvents(52.2, 21.0, 25, "week", 20, "a+b/c==&x");

        assertThat(EVENTER.rawQueries()).singleElement().asString().endsWith("cursor=a%2Bb%2Fc%3D%3D%26x");
    }

    @Test
    void failuresAreNotCached() {
        EVENTER.respondWith(503);
        assertThatThrownBy(() -> client.searchEvents(52.2, 21.0, 25, "week", 20, null))
                .isInstanceOf(EventerApiException.class);

        EVENTER.respondWith(200);
        assertThat(client.searchEvents(52.2, 21.0, 25, "week", 20, null).data().total()).isEqualTo(40);
    }
}
