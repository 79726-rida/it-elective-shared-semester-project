package pl.vistula.eventfinder;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching
public class EventFinderApplication {

    public static void main(String[] args) {
        SpringApplication.run(EventFinderApplication.class, args);
    }
}
