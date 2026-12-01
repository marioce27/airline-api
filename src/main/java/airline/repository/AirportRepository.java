package airline.repository;

import airline.model.Airport;
import airline.model.Flight;

import java.util.List;
import java.util.Optional;

public interface AirportRepository {

    void addAirport(Airport airport);

    List<Airport> findAll();

    Airport findByCode(String code);


}
