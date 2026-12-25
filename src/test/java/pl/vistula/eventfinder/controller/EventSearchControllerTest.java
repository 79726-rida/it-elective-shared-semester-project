package pl.vistula.eventfinder.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import pl.vistula.eventfinder.support.StubEventerServer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EventSearchControllerTest {

    private static final StubEventerServer EVENTER = new StubEventerServer();

    @Autowired
    private MockMvc mockMvc;

    @DynamicPropertySource
    static void useStubServer(DynamicPropertyRegistry registry) {
        registry.add("eventer.base-url", EVENTER::baseUrl);
    }

    @BeforeEach
    void resetStub() {
        EVENTER.reset();
    }

    @Test
    void appliesDefaultsAndReturnsTheNextCursor() throws Exception {
        mockMvc.perform(get("/api/events/search").param("latitude", "52.2").param("longitude", "21.0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nextCursor").value("next"))
                .andExpect(jsonPath("$.total").value(40))
                .andExpect(jsonPath("$.events.length()").value(2));

        assertThat(EVENTER.rawQueries()).singleElement().asString()
                .contains("radiusKm=25", "when=weekend", "limit=20")
                .doesNotContain("cursor");
    }

    @ParameterizedTest
    @CsvSource({
            "latitude, 91",
            "longitude, -181",
            "radiusKm, 0",
            "limit, 51",
            "when, someday",
            "latitude, abc"
    })
    void rejectsInvalidParametersAndNamesThem(String parameter, String value) throws Exception {
        var request = get("/api/events/search").param(parameter, value);
        if (!parameter.equals("latitude")) {
            request.param("latitude", "52.2");
        }
        if (!parameter.equals("longitude")) {
            request.param("longitude", "21.0");
        }

        mockMvc.perform(request)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors." + parameter).isNotEmpty());

        assertThat(EVENTER.rawQueries()).isEmpty();
    }

    @Test
    void rejectsAMissingParameter() throws Exception {
        mockMvc.perform(get("/api/events/search").param("latitude", "52.2"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.longitude").value("is required"));
    }

    @Test
    void mapsAnUpstreamFailureTo502() throws Exception {
        EVENTER.respondWith(500);

        mockMvc.perform(get("/api/events/search").param("latitude", "10").param("longitude", "10"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.message").value("Failed to fetch events from Eventer.im"));
    }

    @Test
    void returns404ForAnUnknownPath() throws Exception {
        mockMvc.perform(get("/no-such-page")).andExpect(status().isNotFound());
    }
}
