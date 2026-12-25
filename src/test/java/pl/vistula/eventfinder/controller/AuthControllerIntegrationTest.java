package pl.vistula.eventfinder.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import pl.vistula.eventfinder.dto.LoginRequest;
import pl.vistula.eventfinder.dto.RegisterRequest;
import pl.vistula.eventfinder.dto.UserResponse;
import pl.vistula.eventfinder.repository.AppUserRepository;
import pl.vistula.eventfinder.support.TestUser;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthControllerIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AppUserRepository userRepository;

    @Test
    void registrationStartsASessionAndLogoutEndsIt() {
        TestUser user = new TestUser(restTemplate, "Session-User");

        assertThat(user.cookie()).contains("HttpOnly").contains("SameSite=Strict");
        assertThat(user.send(GET, "/api/auth/me", null, UserResponse.class).getBody().username())
                .isEqualTo("session-user");

        assertThat(user.send(POST, "/api/auth/logout", null, Void.class).getStatusCode())
                .isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(user.send(GET, "/api/auth/me", null, String.class).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void loginIgnoresUsernameCaseAndRejectsAWrongPassword() throws Exception {
        new TestUser(restTemplate, "login-user");

        assertThat(login("LOGIN-USER", TestUser.PASSWORD)).isEqualTo(200);
        assertThat(login("login-user", "wrong-password")).isEqualTo(401);
        assertThat(login("nobody", TestUser.PASSWORD)).isEqualTo(401);
    }

    @Test
    void rejectsATakenUsernameAndAWeakPassword() throws Exception {
        new TestUser(restTemplate, "taken");

        assertThat(register("Taken", TestUser.PASSWORD)).isEqualTo(409);
        assertThat(register("fresh-user", "short")).isEqualTo(400);
        assertThat(register("no spaces allowed", TestUser.PASSWORD)).isEqualTo(400);
    }

    @Test
    void storesOnlyAHashOfThePassword() {
        new TestUser(restTemplate, "hash-user");

        assertThat(userRepository.findByUsername("hash-user").orElseThrow().getPasswordHash())
                .startsWith("$2")
                .doesNotContain(TestUser.PASSWORD);
    }

    private int login(String username, String password) throws Exception {
        return postStatus("/api/auth/login", new LoginRequest(username, password));
    }

    private int register(String username, String password) throws Exception {
        return postStatus("/api/auth/register", new RegisterRequest(username, password));
    }

    private int postStatus(String path, Object body) throws Exception {
        return mockMvc.perform(post(path)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andReturn().getResponse().getStatus();
    }
}
