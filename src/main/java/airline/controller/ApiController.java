package airline.controller;

import airline.config.AirlineProperties;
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
        return flightService.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @GetMapping("/flights")
    public List<Flight> flights(
            @RequestParam(required = false) String origin,
            @RequestParam(required = false) String destination,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "id") String sort,
            @RequestParam(defaultValue = "asc") String order,
            @RequestParam(required = false) Integer limit) {
        try {
            return flightService.search(origin, destination, status, sort, order, limit);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        }
    }



    @PostMapping("/flights")
    public ResponseEntity<Flight> create(@Valid @RequestBody NewFlight request){

        try {
            Flight saved = flightService.create(request);

            URI location = URI.create("/api/flights/" + saved.id());

            return ResponseEntity.created(location).body(saved);
        }catch (InvalidFlightException ex){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        }
    }


    @PutMapping("/flights/{id}")
    public Flight replace(@PathVariable int id,@Valid @RequestBody NewFlight request){
        try {
            return flightService.replace(id, request).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        }catch(InvalidFlightException ex){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        }
    }


    @PatchMapping("/flights/{id}")
    public Flight update(@PathVariable int id, @RequestBody FlightPatch change){

        return flightService.update(id,change).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }


    @DeleteMapping("/flights/{id}")
    public ResponseEntity<Void> delete(@PathVariable int id) {


        flightService.delete(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        return ResponseEntity.noContent().build();
    }

}