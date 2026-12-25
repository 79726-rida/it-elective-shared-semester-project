package pl.vistula.eventfinder.support;

import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import pl.vistula.eventfinder.dto.RegisterRequest;
import pl.vistula.eventfinder.dto.UserResponse;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

public class TestUser {

    public static final String PASSWORD = UUID.randomUUID().toString();

    private final TestRestTemplate restTemplate;
    private final String cookie;

    public TestUser(TestRestTemplate restTemplate, String username) {
        this.restTemplate = restTemplate;
        ResponseEntity<UserResponse> response = restTemplate.postForEntity(
                "/api/auth/register", new RegisterRequest(username, PASSWORD), UserResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        this.cookie = response.getHeaders().getFirst(HttpHeaders.SET_COOKIE);
    }

    public String cookie() {
        return cookie;
    }

    public <T> ResponseEntity<T> send(HttpMethod method, String path, Object body, Class<T> responseType) {
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.COOKIE, cookie.split(";")[0]);
        return restTemplate.exchange(path, method, new HttpEntity<>(body, headers), responseType);
    }
}
