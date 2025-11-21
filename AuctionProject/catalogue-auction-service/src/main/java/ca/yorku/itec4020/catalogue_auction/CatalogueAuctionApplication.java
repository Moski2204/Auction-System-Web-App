package ca.yorku.itec4020.catalogue_auction;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.TimeZone;

@SpringBootApplication
@EnableScheduling
public class CatalogueAuctionApplication {
    public static void main(String[] args) {
        // Use a consistent JVM timezone (e.g., Toronto) so that
        // @Future checks and end-time calculations match the
        // times entered in the UI.
        TimeZone.setDefault(TimeZone.getTimeZone("America/Toronto"));
        SpringApplication.run(CatalogueAuctionApplication.class, args);
    }
}
