package airline.controller;

import airline.config.AirlineProperties;
import airline.dto.TimetablePage;
import airline.exception.NotFoundException;
import airline.model.Flight;
import airline.dto.FlightPatch;
import airline.service.FlightService;
import airline.exception.InvalidFlightException;
import airline.dto.NewFlight;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

@RestController
@RequestMapping("/api")
public class ApiController {

    private final FlightService flightService;
    private final AirlineProperties airlineProperties;

    public ApiController(FlightService flightService , AirlineProperties airlineProperties) {
        this.flightService = flightService;
        this.airlineProperties = airlineProperties;
    }



    @GetMapping("/status")
    public String status() {
        return "Airline API is running";
    }

    @GetMapping("/info")
    public AirlineProperties info() {
        return new AirlineProperties(
                airlineProperties.name(),
                airlineProperties.hub(),
                airlineProperties.freeBaggageKg()
        );
    }

    @GetMapping("/flights/{id}")
    public Flight byId(@PathVariable int id) {
        return flightService.findById(id).orElseThrow(() -> new NotFoundException("There is no flight with this id:" + id));
    }

    @GetMapping("/flights")
    public List<Flight> flights(
            @RequestParam(required = false) String origin,
            @RequestParam(required = false) String destination,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "id") String sort,
            @RequestParam(defaultValue = "asc") String order,
            @RequestParam(required = false) Integer limit) {

            return flightService.search(origin, destination, status, sort, order, limit);
    }

    @GetMapping("/timetable")
    public TimetablePage timetable(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(required = false) String origin,
            @RequestParam(required = false) String destination,
            @RequestParam(required = false) String status
    ){
        return flightService.timeTable(page, size, origin, destination, status);
    }



    @PostMapping("/flights")
    public ResponseEntity<Flight> create(@Valid @RequestBody NewFlight request){

            Flight saved = flightService.create(request);

            URI location = URI.create("/api/flights/" + saved.getId());

            return ResponseEntity.created(location).body(saved);
    }


    @PutMapping("/flights/{id}")
    public Flight replace(@PathVariable int id,@Valid @RequestBody NewFlight request){

            return flightService.replace(id, request).orElseThrow(() -> new NotFoundException("There is no flight with this id: " + id));

    }


    @PatchMapping("/flights/{id}")
    public Flight update(@PathVariable int id,@Valid @RequestBody FlightPatch change){

        return flightService.update(id,change).orElseThrow(() -> new NotFoundException("There is no flight with this id: " + id));
    }


    @DeleteMapping("/flights/{id}")
    public ResponseEntity<Void> delete(@PathVariable int id) {


        flightService.delete(id).orElseThrow(() -> new NotFoundException("There is no flight with this id: " + id));

        return ResponseEntity.noContent().build();
    }


}