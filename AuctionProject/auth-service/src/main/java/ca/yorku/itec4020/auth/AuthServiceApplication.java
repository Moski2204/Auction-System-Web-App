package ca.yorku.itec4020.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestTemplate;

import java.util.TimeZone;

@SpringBootApplication
public class AuthServiceApplication {
    public static void main(String[] args) {
        // Align JVM timezone with local (e.g., Toronto) so
        // date/time validation like @Future uses the same clock
        // as the values entered in the browser.
        TimeZone.setDefault(TimeZone.getTimeZone("America/Toronto"));
        SpringApplication.run(AuthServiceApplication.class, args);
    }

    @Bean
    public RestTemplate restTemplate(RestTemplateBuilder builder) {
        return builder.build();
    }
}
