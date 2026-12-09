package airline.controller;

import airline.exception.NotFoundException;
import airline.model.Airport;
import airline.service.AirportService;
import airline.model.Flight;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.List;

@Tag(name = "Airports")
@RestController
@RequestMapping("/api/airports")
public class AirportController {

    private final AirportService airportService;

    public AirportController(AirportService airportService) {
        this.airportService = airportService;
    }

    @Operation(summary = "List all airports")
    @GetMapping
    public List<Airport> all() {
        return airportService.all();
    }

    @Operation(summary = "Get one airport by its code")
    @GetMapping("/{code}")
    public Airport byCode(@PathVariable String code) {
        return airportService.findByCode(code)
                .orElseThrow(() -> new NotFoundException("There is no airport with this code: " + code ));
    }

    @Operation(summary = "Departures from an airport, earliest first")
    @GetMapping("/{code}/departures")
    public List<Flight> departures(@PathVariable String code) {
        return airportService.departuresFor(code)
                .orElseThrow(() -> new NotFoundException("There is no airport with this code: " + code ));
    }
}