package pl.vistula.eventfinder.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI eventFinderApi() {
        return new OpenAPI().info(new Info()
                .title("EventFinder API")
                .version("1.0")
                .description("Search events and keep a personal list of favorites. "
                        + "The favorites endpoints need a session: call /api/auth/login "
                        + "or /api/auth/register here first, the browser then keeps the cookie."));
    }
}
