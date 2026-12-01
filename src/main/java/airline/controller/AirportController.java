package airline.controller;

import airline.exception.NotFoundException;
import airline.model.Airport;
import airline.service.AirportService;
import airline.model.Flight;


import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.List;
@RestController
@RequestMapping("/api/airports")
public class AirportController {

    private final AirportService airportService;

    public AirportController(AirportService airportService) {
        this.airportService = airportService;
    }

    @GetMapping
    public List<Airport> all() {
        return airportService.all();
    }

    @GetMapping("/{code}")
    public Airport byCode(@PathVariable String code) {
        return airportService.findByCode(code)
                .orElseThrow(() -> new NotFoundException("There is no airport with this code: " + code ));
    }

    @GetMapping("/{code}/departures")
    public List<Flight> departures(@PathVariable String code) {
        return airportService.departuresFor(code)
                .orElseThrow(() -> new NotFoundException("There is no airport with this code: " + code ));
    }
}