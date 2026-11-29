package airline;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

// Starts the airline backend. Run this class, then open http://localhost:8080
// You do not need to change this file. Your own classes go in this package or in packages below it.


@SpringBootApplication
@ConfigurationPropertiesScan
public class AirlineApplication {

    public static void main(String[] args) {
        SpringApplication.run(AirlineApplication.class, args);
    }
}
