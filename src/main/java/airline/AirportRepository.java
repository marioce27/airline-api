package airline;

import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class AirportRepository {

    private final Map<String, Airport> airportByCode = new HashMap<>();

    public AirportRepository() {
        addAirport(new Airport("FCO", "Rome Fiumicino Airport", "Rome", "Italy"));
        addAirport(new Airport("HEL", "Helsinki Airport", "Helsinki", "Finland"));
        addAirport(new Airport("IST", "Istanbul Airport", "Istanbul", "Turkey"));
        addAirport(new Airport("TIA", "Tirana International Airport", "Tirana", "Albania"));
        addAirport(new Airport("VIE", "Vienna International Airport", "Vienna", "Austria"));
    }

    private void addAirport(Airport airport) {
        airportByCode.put(airport.code().toUpperCase(), airport);
    }

    public List<Airport> findAll() {
        return airportByCode.values().stream()
                .sorted(Comparator.comparing(Airport::code))
                .toList();
    }

    public Airport findByCode(String code) {
        if (code == null) {
            return null;
        }
        return airportByCode.get(code.toUpperCase());
    }
}