package airline;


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

    private final AirportRepository airportRepository;
    private final InMemoryFlightRepository flightRepository;

    public AirportController(AirportRepository airportRepository, InMemoryFlightRepository flightRepository) {
        this.airportRepository = airportRepository;
        this.flightRepository = flightRepository;
    }



    @GetMapping
    public List<Airport> all(){
        return airportRepository.findAll();
    }

    @GetMapping("/{code}")
    public Airport byCode(@PathVariable String code){

        Airport found = airportRepository.findByCode(code.toUpperCase());

        if(found == null){
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        return found;
    }


    @GetMapping("/{code}/departures")
    public List<Flight> departures(@PathVariable String code) {
        Airport airport = airportRepository.findByCode(code);
        if (airport == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        return flightRepository.findAll().stream()
                .filter(flight -> flight.origin().equalsIgnoreCase(code))
                .sorted(Comparator.comparing(Flight::departureTime))
                .toList();
    }



}
