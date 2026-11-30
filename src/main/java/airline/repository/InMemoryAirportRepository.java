package airline.repository;

import airline.model.Airport;

import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryAirportRepository implements AirportRepository {

    private final Map<String, Airport> airportByCode = new ConcurrentHashMap<>();

    public InMemoryAirportRepository() {
        addAirport(new Airport("FCO", "Rome Fiumicino Airport", "Rome", "Italy"));
        addAirport(new Airport("HEL", "Helsinki Airport", "Helsinki", "Finland"));
        addAirport(new Airport("IST", "Istanbul Airport", "Istanbul", "Turkey"));
        addAirport(new Airport("TIA", "Tirana International Airport", "Tirana", "Albania"));
        addAirport(new Airport("VIE", "Vienna International Airport", "Vienna", "Austria"));
    }

    @Override
    public void addAirport(Airport airport) {

        airportByCode.put(airport.code().toUpperCase(), airport);
    }

    @Override
    public List<Airport> findAll() {
        return airportByCode.values().stream()
                .sorted(Comparator.comparing(Airport::code))
                .toList();
    }

    @Override
    public Airport findByCode(String code) {
        if (code == null) {
            return null;
        }
        return airportByCode.get(code.toUpperCase());
    }
}