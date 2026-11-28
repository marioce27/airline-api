package airline;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

@RestController
@RequestMapping("/api")
public class ApiController {

    private final FlightRepository flightRepository;

    public ApiController(FlightRepository flightRepository) {
        this.flightRepository = flightRepository;
    }

    @GetMapping("/status")
    public String status() {
        return "Airline API is running";
    }

    @GetMapping("/flights/{id}")
    public Flight byId(@PathVariable int id) {
        if (id <= 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        Flight flight = flightRepository.findById(id);

        if (flight == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        return flight;
    }

    @GetMapping("/flights")
    public List<Flight> flights(
            @RequestParam(required = false) String origin,
            @RequestParam(required = false) String destination,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "id") String sort,
            @RequestParam(defaultValue = "asc") String order,
            @RequestParam(required = false) Integer limit) {


        //check if FlightStatus is OK
        FlightStatus statusFilter = null;
        if (status != null) {
            if (!status.equals("SCHEDULED") && !status.equals("CANCELLED")) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid status");
            }
            statusFilter = FlightStatus.valueOf(status);
        }

        //check if limit is OK
        if (limit != null && limit < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "limit must be at least 1");
        }

        //Check if order fits "desc" and "asc"
        if (!order.equals("asc") && !order.equals("desc")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "order must be asc or desc");
        }

        //if the order equals desc, reverse the comparator
        Comparator<Flight> comparator = comparatorFor(sort);
        if (order.equals("desc")) {
            comparator = comparator.reversed();
        }

        final FlightStatus expectedStatus = statusFilter;
        Stream<Flight> stream = flightRepository.findAll().stream()
                .filter(flight -> origin == null || flight.origin().equalsIgnoreCase(origin))
                .filter(flight -> destination == null || flight.destination().equalsIgnoreCase(destination))
                .filter(flight -> expectedStatus == null || flight.status() == expectedStatus)
                .sorted(comparator);

        if (limit != null) {
            stream = stream.limit(limit);
        }

        return stream.toList();
    }



    @PostMapping("/flights")
    public ResponseEntity<Flight> create(@RequestBody NewFlight request){

        Flight saved = flightRepository.save(request);

        URI location = URI.create("/api/flights/" + saved.id());

        return ResponseEntity.created(location).body(saved);
    }


    @PutMapping("/flights/{id}")
    public Flight replace(@PathVariable int id, @RequestBody NewFlight request){

        Flight updated = flightRepository.update(id, request);
        if( updated == null ){
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        return updated;
    }


    @PatchMapping("/flights/{id}")
    public Flight update(@PathVariable int id, @RequestBody FlightPatch change){

        Flight patched = flightRepository.patch(id, change);

        if(patched == null){
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }



        return patched;
    }


    @DeleteMapping("/flights/{id}")
    public ResponseEntity<Void> delete(@PathVariable int id){

        Flight removed = flightRepository.remove(id);

        if(removed == null){
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        return ResponseEntity.noContent().build();
    }

    private Comparator<Flight> comparatorFor(String sort) {
        return switch (sort) {
            case "id" -> Comparator.comparingInt(Flight::id);
            case "flightNumber" -> Comparator.comparing(Flight::flightNumber);
            case "departureTime" -> Comparator.comparing(Flight::departureTime);
            case "totalSeats" -> Comparator.comparingInt(Flight::totalSeats);
            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Unknown sort field: " + sort);
        };
    }
    public List<Flight> all() {
        return flightRepository.findAll();
    }
}