package airline.repository;

import airline.model.Flight;
import airline.dto.FlightPatch;
import airline.dto.NewFlight;

import java.util.List;

public interface FlightRepository {

    List<Flight> findAll();

    Flight findById(int id);

    Flight save(NewFlight request);

    Flight update(int id, NewFlight request);

    Flight patch( int id, FlightPatch change);

    Flight remove( int id);
}
