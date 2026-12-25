package pl.vistula.eventfinder.controller;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import pl.vistula.eventfinder.dto.FavoriteEventResponse;
import pl.vistula.eventfinder.dto.SaveFavoriteRequest;
import pl.vistula.eventfinder.support.TestUser;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class FavoriteSearchIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    private TestUser user;

    @BeforeEach
    void saveFourFavorites() {
        user = new TestUser(restTemplate, "u" + UUID.randomUUID().toString().substring(0, 8));
        save("Jazz Night", "music-jazz", "Jazz", 5, false, "with Ola");
        save("Blues Evening", "music-jazz", "Jazz", -5, false, null);
        save("Street Food Fair", "food", "Food", 2, true, "100% vegan");
        save("Mystery Event", null, null, null, null, null);

        TestUser someoneElse = new TestUser(restTemplate, "o" + UUID.randomUUID().toString().substring(0, 8));
        someoneElse.send(POST, "/api/favorites", request("Jazz Night", "music-jazz", "Jazz", 5, false, null),
                String.class);
    }

    @Test
    void sortsByDateWithUndatedEventsLastUnlessAskedOtherwise() {
        assertThat(names("")).containsExactly("Blues Evening", "Street Food Fair", "Jazz Night", "Mystery Event");
        assertThat(names("?sort=name")).containsExactly("Blues Evening", "Jazz Night", "Mystery Event", "Street Food Fair");
        assertThat(names("?sort=saved")).containsExactly("Mystery Event", "Street Food Fair", "Blues Evening", "Jazz Night");
    }

    @Test
    void filtersByTextCategoryAndDate() {
        assertThat(names("?q=OLA")).containsExactly("Jazz Night");
        assertThat(names("?q=fair")).containsExactly("Street Food Fair");
        assertThat(names("?q=_")).isEmpty();
        assertThat(names("?category=music-jazz")).containsExactly("Blues Evening", "Jazz Night");
        assertThat(names("?category=music-jazz&upcomingOnly=true")).containsExactly("Jazz Night");
        assertThat(user.send(GET, "/api/favorites?sort=price", null, String.class).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void summarizesFavoritesPerCategory() {
        JsonNode stats = user.send(GET, "/api/favorites/stats", null, JsonNode.class).getBody();

        assertThat(stats).hasSize(3);
        JsonNode jazz = stats.get(0);
        assertThat(jazz.get("categoryName").asText()).isEqualTo("Jazz");
        assertThat(jazz.get("total").asInt()).isEqualTo(2);
        assertThat(jazz.get("upcoming").asInt()).isEqualTo(1);
        assertThat(jazz.get("free").asInt()).isZero();
        assertThat(jazz.get("sharePercent").asDouble()).isEqualTo(50.0);
        assertThat(stats.get(1).get("categoryName").asText()).isEqualTo("Food");
        assertThat(stats.get(1).get("free").asInt()).isEqualTo(1);
        assertThat(stats.get(2).get("categoryName").asText()).isEqualTo("Other");
    }

    private List<String> names(String query) {
        FavoriteEventResponse[] favorites =
                user.send(GET, "/api/favorites" + query, null, FavoriteEventResponse[].class).getBody();
        return Arrays.stream(favorites).map(FavoriteEventResponse::name).toList();
    }

    private void save(String name, String categoryKey, String categoryName, Integer startsInDays,
                      Boolean isFree, String notes) {
        assertThat(user.send(POST, "/api/favorites",
                request(name, categoryKey, categoryName, startsInDays, isFree, notes), String.class)
                .getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    private static SaveFavoriteRequest request(String name, String categoryKey, String categoryName,
                                               Integer startsInDays, Boolean isFree, String notes) {
        Instant startsAt = startsInDays == null ? null : Instant.now().plus(startsInDays, ChronoUnit.DAYS);
        return new SaveFavoriteRequest(name, name, startsAt, null, null, "Warszawa", categoryKey, categoryName,
                null, null, null, isFree, null, null, notes);
    }
}
