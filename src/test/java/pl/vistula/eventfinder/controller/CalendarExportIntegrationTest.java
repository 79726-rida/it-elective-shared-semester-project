package pl.vistula.eventfinder.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import pl.vistula.eventfinder.dto.FavoriteEventResponse;
import pl.vistula.eventfinder.dto.SaveFavoriteRequest;
import pl.vistula.eventfinder.support.TestUser;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class CalendarExportIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    private TestUser user;

    @BeforeEach
    void register() {
        user = newUser();
    }

    @Test
    void downloadsASavedEventAsACalendarFile() {
        String path = save("Święto Muzyki", Instant.parse("2027-01-15T18:00:00Z"));

        ResponseEntity<String> response = user.send(GET, path, null, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getContentType()).hasToString("text/calendar;charset=UTF-8");
        assertThat(response.getHeaders().getContentDisposition().getFilename()).endsWith(".ics");
        assertThat(response.getBody()).contains("SUMMARY:Święto Muzyki", "DTSTART:20270115T180000Z");
    }

    @Test
    void returnsNotFoundForAnUndatedEventOrSomeoneElsesEvent() {
        String undated = save("Mystery", null);
        String dated = save("Jazz", Instant.parse("2027-01-15T18:00:00Z"));

        ResponseEntity<String> response = user.send(GET, undated, null, String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).contains("no date yet");
        assertThat(newUser().send(GET, dated, null, String.class).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void requiresLogin() {
        assertThat(restTemplate.getForEntity("/api/favorites/1/calendar", String.class).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private TestUser newUser() {
        return new TestUser(restTemplate, "c" + UUID.randomUUID().toString().substring(0, 8));
    }

    private String save(String name, Instant startsAt) {
        SaveFavoriteRequest request = new SaveFavoriteRequest(name, name, startsAt, null, null, "Warszawa",
                null, null, null, null, null, null, null, null, null);
        FavoriteEventResponse saved =
                user.send(POST, "/api/favorites", request, FavoriteEventResponse.class).getBody();
        return "/api/favorites/" + saved.id() + "/calendar";
    }
}
