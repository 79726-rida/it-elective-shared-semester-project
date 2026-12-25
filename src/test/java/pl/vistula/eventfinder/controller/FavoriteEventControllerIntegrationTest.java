package pl.vistula.eventfinder.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import pl.vistula.eventfinder.dto.FavoriteEventResponse;
import pl.vistula.eventfinder.dto.SaveFavoriteRequest;
import pl.vistula.eventfinder.dto.UpdateFavoriteRequest;
import pl.vistula.eventfinder.support.TestUser;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class FavoriteEventControllerIntegrationTest {

    private static final String URL = "/api/favorites";

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void supportsTheFullCrudLifecycle() {
        TestUser user = new TestUser(restTemplate, "crud-user");
        SaveFavoriteRequest request = favorite("it-evt-1", "Bring a blanket");

        var created = user.send(POST, URL, request, FavoriteEventResponse.class);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Long id = created.getBody().id();
        assertThat(id).isNotNull();
        assertThat(created.getBody().startsAt()).isEqualTo(request.startsAt());

        var list = user.send(GET, URL, null, FavoriteEventResponse[].class);
        assertThat(list.getBody()).extracting(FavoriteEventResponse::externalEventId).containsExactly("it-evt-1");

        assertThat(user.send(POST, URL, request, String.class).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        user.send(PUT, URL + "/" + id, new UpdateFavoriteRequest("Updated note"), FavoriteEventResponse.class);
        var afterUpdate = user.send(GET, URL + "/" + id, null, FavoriteEventResponse.class);
        assertThat(afterUpdate.getBody().notes()).isEqualTo("Updated note");

        assertThat(user.send(DELETE, URL + "/" + id, null, Void.class).getStatusCode())
                .isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(user.send(GET, URL + "/" + id, null, String.class).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void usersCannotSeeOrChangeEachOthersFavorites() {
        TestUser anna = new TestUser(restTemplate, "anna");
        TestUser piotr = new TestUser(restTemplate, "piotr");
        Long annasId = anna.send(POST, URL, favorite("shared-evt", "Anna's note"), FavoriteEventResponse.class)
                .getBody().id();

        assertThat(piotr.send(GET, URL, null, FavoriteEventResponse[].class).getBody()).isEmpty();
        assertThat(piotr.send(GET, URL + "/" + annasId, null, String.class).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(piotr.send(PUT, URL + "/" + annasId, new UpdateFavoriteRequest("hacked"), String.class)
                .getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(piotr.send(DELETE, URL + "/" + annasId, null, String.class).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);

        assertThat(piotr.send(POST, URL, favorite("shared-evt", null), String.class).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);
        assertThat(anna.send(GET, URL + "/" + annasId, null, FavoriteEventResponse.class).getBody().notes())
                .isEqualTo("Anna's note");
    }

    @Test
    void rejectsAnonymousAndInvalidRequests() {
        assertThat(restTemplate.getForEntity(URL, String.class).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        TestUser user = new TestUser(restTemplate, "validation-user");
        assertThat(user.send(POST, URL, favorite(" ", null), String.class).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(user.send(POST, URL, favorite("evt", "x".repeat(1001)), String.class).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    private static SaveFavoriteRequest favorite(String externalEventId, String notes) {
        return new SaveFavoriteRequest(externalEventId, "Open Air Cinema",
                Instant.parse("2026-07-10T20:00:00Z"), Instant.parse("2026-07-10T23:00:00Z"),
                "Park Praski", "Warszawa", "film-outdoor", "Open air cinema", "https://img",
                52.25, 21.03, true, "PLN", 0L, notes);
    }
}
