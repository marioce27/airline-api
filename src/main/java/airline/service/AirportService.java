package airline.service;

import airline.model.Airport;
import airline.model.Flight;
import airline.repository.AirportRepository;
import airline.repository.FlightRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class AirportService {

    private final AirportRepository airportRepository;
    private final FlightRepository flightRepository;

    public AirportService(AirportRepository airportRepository, FlightRepository flightRepository) {
        this.airportRepository = airportRepository;
        this.flightRepository = flightRepository;
    }

    public List<Airport> all() {

        return airportRepository.findAllByOrderByCodeAsc();
    }

    public Optional<Airport> findByCode(String code) {
        if (code == null) {
            return Optional.empty();
        }
        return airportRepository.findById(code.toUpperCase());
    }

    public Optional<List<Flight>> departuresFor(String code) {
        if (findByCode(code).isEmpty()) {
            return Optional.empty();
        }

        String normalizedCode = code.trim().toUpperCase();
        List<Flight> departures = flightRepository.findByOriginIgnoreCase(normalizedCode);
        return Optional.of(departures);
    }
}