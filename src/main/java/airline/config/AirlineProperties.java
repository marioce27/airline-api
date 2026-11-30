package airline.config;


import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@ConfigurationProperties(prefix ="airline")
public record AirlineProperties(
     String name,
     String hub,
     int freeBaggageKg
) { }
