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

import javax.swing.text.html.Option;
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


    public Optional<Flight> findById(int id) {

        if (id <= 0) {
            return Optional.empty();
        }

        return flightRepository.findById(id);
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
                .filter(flight -> origin == null || flight.getOrigin().equalsIgnoreCase(origin))
                .filter(flight -> destination == null || flight.getDestination().equalsIgnoreCase(destination))
                .filter(flight -> expectedStatus == null || flight.getStatus() == expectedStatus)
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
                .filter(existing -> currentFlightId == null || existing.getId() != currentFlightId)
                .ifPresent(existing -> {
                    throw new DuplicateFlightNumberException(flightNumber);
                });
    }


    public Flight create(NewFlight request) {
        validateRoute(request);
        ensureUniqueFlightNumber(request.flightNumber(), null);

        Flight flight = new Flight(
                request.flightNumber(),
                request.origin(),
                request.destination(),
                request.departureTime(),
                request.totalSeats(),
                FlightStatus.SCHEDULED
        );
        return flightRepository.save(flight);
    }

    public Optional<Flight> replace(int id, NewFlight request) {
        validateRoute(request);
        ensureUniqueFlightNumber(request.flightNumber(), id);

        return flightRepository.findById(id).map(existing -> {
            existing.setFlightNumber(request.flightNumber());

            existing.setOrigin(request.origin());

            existing.setDestination(request.destination());

            existing.setDepartureTime(request.departureTime());

            existing.setTotalSeats(request.totalSeats());

            return flightRepository.save(existing);
        });
    }

    public Optional<Flight> update(int id, FlightPatch change){

       if( id <= 0){
           return Optional.empty();
       }

        return flightRepository.findById(id).map(existing -> {

            if (change.departureTime() != null) {
                existing.setDepartureTime(change.departureTime());
            }

            if (change.status() != null) {
                existing.setStatus(change.status());
            }

            return flightRepository.save(existing);
        });
    }

    public Optional<Flight> delete(int id){

        if(id <= 0){
            return Optional.empty();
        }

        return flightRepository.findById(id).map(existing -> {
            flightRepository.delete(existing);
            return existing;
        });
    }

    public List<Flight> all() {
        return flightRepository.findAll();
    }

    private Comparator<Flight> comparatorFor(String sort) {
        return switch (sort) {
            case "id" -> Comparator.comparingInt(Flight::getId);
            case "flightNumber" -> Comparator.comparing(Flight::getFlightNumber);
            case "departureTime" -> Comparator.comparing(Flight::getDepartureTime);
            case "totalSeats" -> Comparator.comparingInt(Flight::getTotalSeats);
            default -> throw new IllegalArgumentException("Unknown sort field: " + sort);
        };
    }

}
