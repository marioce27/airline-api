package airline.service;

import airline.model.Airport;
import airline.repository.AirportRepository;
import airline.model.Flight;


import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class AirportService {

    private final AirportRepository airportRepository;
    private final FlightService flightService;

    public AirportService(AirportRepository airportRepository, FlightService flightService) {
        this.airportRepository = airportRepository;
        this.flightService = flightService;
    }

    public List<Airport> all() {
        return airportRepository.findAll();
    }

    public Optional<Airport> findByCode(String code) {
        if (code == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(airportRepository.findByCode(code.toUpperCase()));
    }

    public Optional<List<Flight>> departuresFor(String code) {
        if (findByCode(code).isEmpty()) {
            return Optional.empty();
        }

        List<Flight> departures = flightService.all().stream()
                .filter(flight -> flight.getOrigin().equalsIgnoreCase(code))
                .sorted(Comparator.comparing(Flight::getDepartureTime))
                .toList();

        return Optional.of(departures);
    }
}
