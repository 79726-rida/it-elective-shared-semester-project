package pl.vistula.eventfinder.controller;

import pl.vistula.eventfinder.dto.FavoriteEventResponse;
import pl.vistula.eventfinder.dto.SaveFavoriteRequest;
import pl.vistula.eventfinder.dto.UpdateFavoriteRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end test of the favorites CRUD flow against a real (in-memory H2)
 * database, exercising create, read, update and delete through the actual
 * REST endpoints.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class FavoriteEventControllerIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void supportsTheFullCrudLifecycle() {
        String baseUrl = "http://localhost:" + port + "/api/favorites";

        SaveFavoriteRequest createRequest = new SaveFavoriteRequest(
                "it-evt-1", "Open Air Cinema", "2026-07-10T20:00:00Z", "2026-07-10T23:00:00Z",
                "Park Praski", "Warszawa", "film-outdoor", "Open air cinema", "https://img",
                52.25, 21.03, true, "PLN", 0L, "Bring a blanket");

        ResponseEntity<FavoriteEventResponse> createResponse =
                restTemplate.postForEntity(baseUrl, createRequest, FavoriteEventResponse.class);
        assertThat(createResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Long id = createResponse.getBody().id();
        assertThat(id).isNotNull();

        ResponseEntity<FavoriteEventResponse[]> listResponse =
                restTemplate.getForEntity(baseUrl, FavoriteEventResponse[].class);
        assertThat(listResponse.getBody()).extracting(FavoriteEventResponse::externalEventId)
                .contains("it-evt-1");

        ResponseEntity<FavoriteEventResponse> duplicateResponse =
                restTemplate.postForEntity(baseUrl, createRequest, FavoriteEventResponse.class);
        assertThat(duplicateResponse.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        restTemplate.put(baseUrl + "/" + id, new UpdateFavoriteRequest("Updated note"));
        ResponseEntity<FavoriteEventResponse> afterUpdate =
                restTemplate.getForEntity(baseUrl + "/" + id, FavoriteEventResponse.class);
        assertThat(afterUpdate.getBody().notes()).isEqualTo("Updated note");

        restTemplate.delete(baseUrl + "/" + id);
        ResponseEntity<FavoriteEventResponse> afterDelete =
                restTemplate.getForEntity(baseUrl + "/" + id, FavoriteEventResponse.class);
        assertThat(afterDelete.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}
