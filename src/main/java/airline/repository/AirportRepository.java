package airline.repository;

import airline.model.Airport;


import java.util.List;

public interface AirportRepository {

    void addAirport(Airport airport);

    List<Airport> findAll();

    Airport findByCode(String code);

}
