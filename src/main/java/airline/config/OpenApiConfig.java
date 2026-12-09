package airline.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI airlineApi() {
        return new OpenAPI().info(new Info()
                .title("Airline API")
                .description("REST API of a small airline: flights, a paged timetable, passengers, "
                        + "bookings with overbooking protection and a standby list, luggage fees, "
                        + "passenger manifests and sales reports.")
                .version("1.0.0"));
    }
}