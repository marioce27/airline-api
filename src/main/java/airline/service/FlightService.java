package airline.service;

import airline.exception.DuplicateFlightNumberException;
import airline.repository.AirportRepository;
import airline.model.Flight;
import airline.dto.FlightPatch;
import airline.repository.FlightRepository;
import airline.model.FlightStatus;
import airline.exception.InvalidFlightException;
import airline.dto.NewFlight;



import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

@Service
public class FlightService {



    private final FlightRepository flightRepository;
    private final AirportRepository airportRepository;

    public FlightService(FlightRepository flightRepository, AirportRepository airportRepository){
        this.airportRepository = airportRepository;
        this.flightRepository = flightRepository;
    }


    public Optional<Flight> findById(int id){

        if(id <= 0){
            return Optional.empty();
        }

        return Optional.ofNullable(flightRepository.findById(id));

    }

    public List<Flight> search(
            String origin,
            String destination,
            String status,
            String sort,
            String order,
            Integer limit) {


        //check if FlightStatus is OK
        FlightStatus statusFilter = null;

        if (status != null) {
            if (!status.equals("SCHEDULED") && !status.equals("CANCELLED")) {
                throw new IllegalArgumentException("Invalid status!");
            }
            statusFilter = FlightStatus.valueOf(status);
        }

        //check if limit is OK
        if (limit != null && limit < 1) {
            throw new IllegalArgumentException("limit must be at least 1");
        }

        //Check if order fits "desc" and "asc"
        if (!order.equals("asc") && !order.equals("desc")) {
            throw new IllegalArgumentException("order must be asc or desc");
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

    public void validateRoute( NewFlight request){

        String origin = request.origin().toUpperCase();
        String destination = request.destination().toUpperCase();

        if(origin.equals(destination)){
            throw new InvalidFlightException("Origin and destination must be different!");
        }

        if(airportRepository.findByCode(origin) == null){
            throw new InvalidFlightException("Unknown origin airport: " + origin);
        }

        if(airportRepository.findByCode(destination) == null){
            throw new InvalidFlightException(("Unknown destination airport: "+ destination));
        }

    }

    private void ensureUniqueFlightNumber(String flightNumber, Integer currentFlightId) {
        flightRepository.findByFlightNumber(flightNumber)
                .filter(existing -> currentFlightId == null || existing.id() != currentFlightId)
                .ifPresent(existing -> {
                    throw new DuplicateFlightNumberException(flightNumber);
                });
    }


    public Flight create(NewFlight request){
        validateRoute(request);
        ensureUniqueFlightNumber(request.flightNumber(), null);
        return flightRepository.save(request);
    }

    public Optional<Flight> replace(int id, NewFlight request) {
        validateRoute(request);
        ensureUniqueFlightNumber(request.flightNumber(), id);

        return Optional.ofNullable(flightRepository.update(id, request));
    }

    public Optional<Flight> update(int id, FlightPatch change){

       return Optional.ofNullable( flightRepository.patch(id,change));
    }

    public Optional<Flight> delete(int id){

        if(id <= 0){
            return Optional.empty();
        }

        return Optional.ofNullable( flightRepository.remove(id));
    }

    public List<Flight> all() {
        return flightRepository.findAll();
    }

    private Comparator<Flight> comparatorFor(String sort) {
        return switch (sort) {
            case "id" -> Comparator.comparingInt(Flight::id);
            case "flightNumber" -> Comparator.comparing(Flight::flightNumber);
            case "departureTime" -> Comparator.comparing(Flight::departureTime);
            case "totalSeats" -> Comparator.comparingInt(Flight::totalSeats);
            default -> throw new IllegalArgumentException("Unknown sort field: " + sort);
        };
    }

}
