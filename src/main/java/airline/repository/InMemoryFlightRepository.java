package airline.repository;

import airline.model.Flight;
import airline.dto.FlightPatch;
import airline.model.FlightStatus;
import airline.dto.NewFlight;


import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;


//A Repository is a class whose only job is to store, retrieve, and manage data for your application. Test first with this then SQL
@Repository
public class InMemoryFlightRepository  implements FlightRepository {


    //
    private final AtomicInteger lastId = new AtomicInteger(6);

    private final Map<Integer, Flight> flightsById = new ConcurrentHashMap<>();

    public InMemoryFlightRepository() {
        flightsById.put(1, new Flight(1, "AL101", "TIA", "VIE", LocalDateTime.of(2027, 3, 1, 8, 30), 180,FlightStatus.SCHEDULED));
        flightsById.put(2, new Flight(2, "AL102", "VIE", "TIA", LocalDateTime.of(2027, 3, 1, 12, 15), 174,FlightStatus.SCHEDULED));
        flightsById.put(3, new Flight(3, "AL205", "TIA", "FCO", LocalDateTime.of(2027, 3, 1, 7, 5), 120,FlightStatus.SCHEDULED));
        flightsById.put(4, new Flight(4, "AL310", "VIE", "HEL", LocalDateTime.of(2027, 3, 2, 9, 40), 150,FlightStatus.SCHEDULED));
        flightsById.put(5, new Flight(5, "AL311", "HEL", "VIE", LocalDateTime.of(2027, 3, 2, 14, 20), 144,FlightStatus.SCHEDULED));
        flightsById.put(6, new Flight(6, "AL420", "TIA", "IST", LocalDateTime.of(2027, 2, 28, 22, 50), 200,FlightStatus.SCHEDULED));
    }



    //returns all flights objects stored in a List
    @Override
    public List<Flight> findAll(){

        List<Flight> result = new ArrayList<>();

        for(Flight flight: flightsById.values()){
            result.add(flight);
        }

        return result;
    }

    //returns the Flight object we want by its id
    @Override
    public Flight findById(int id){
        return flightsById.get(id);
    }



    //used to add a new flight, we increment id so no dublicates or issues.
    @Override
    public Flight save(NewFlight request){

        int id = lastId.incrementAndGet();

        Flight flight = new Flight( id, request.flightNumber(), request.origin(), request.destination(), request.departureTime(), request.totalSeats(), FlightStatus.SCHEDULED);

        flightsById.put(id,flight);

        return flight;
    }


    @Override
    public Flight update(int id, NewFlight request){

        if(!flightsById.containsKey(id)){
            return null;
        }

        Flight existing = flightsById.get(id);
        if(existing == null){
            return null;
        }

        Flight updated = new Flight( id, request.flightNumber(), request.origin(), request.destination(), request.departureTime(), request.totalSeats(), existing.status());

        flightsById.put(id,updated);

        return updated;
    }

    @Override
    public Flight patch( int id, FlightPatch change){

        Flight existing = flightsById.get(id);
        if(existing == null){
            return null;
        }

        // 1. Start with the old values
        LocalDateTime departureTime = existing.departureTime();
        FlightStatus status = existing.status();

        // 2. Overwrite only if the request included a new value
        if( change.departureTime() != null){
            departureTime = change.departureTime();
        }
        if(change.status() != null){
            status = change.status();
        }

        // 3. Build a new Flight keeping everything else from "existing"

        Flight updated = new Flight( existing.id(),
                existing.flightNumber(),
                existing.origin(),
                existing.destination(),
                departureTime,
                existing.totalSeats(),
                status);

        flightsById.put(id, updated);

        return updated;
    }

    @Override
    public Flight remove( int id){
        return flightsById.remove(id);
    }

    @Override
    public Optional<Flight> findByFlightNumber(String flightNumber) {
        if (flightNumber == null) {
            return Optional.empty();
        }
        return flightsById.values().stream()
                .filter(f -> f.flightNumber().equalsIgnoreCase(flightNumber))
                .findFirst();
    }

}
