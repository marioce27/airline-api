package airline.service;

import airline.dto.TimetablePage;
import airline.exception.ConflictException;
import airline.exception.DuplicateFlightNumberException;
import airline.model.BookingStatus;
import airline.repository.AirportRepository;
import airline.model.Flight;
import airline.dto.FlightPatch;
import airline.repository.BookingRepository;
import airline.repository.FlightRepository;
import airline.model.FlightStatus;
import airline.exception.InvalidFlightException;
import airline.dto.NewFlight;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.Pageable;
import javax.swing.text.html.Option;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

@Service
public class FlightService {


    private static final int MAX_PAGE_SIZE = 50;
    private final FlightRepository flightRepository;
    private final AirportRepository airportRepository;
    private final BookingRepository bookingRepository;
    private final BookingService bookingService;


    public FlightService(FlightRepository flightRepository,
                         AirportRepository airportRepository,
                         BookingRepository bookingRepository,
                         BookingService bookingService){
        this.airportRepository = airportRepository;
        this.flightRepository = flightRepository;
        this.bookingRepository = bookingRepository;
        this.bookingService = bookingService;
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

        String normalizedOrigin = (origin == null || origin.isBlank()) ? null : origin.trim().toUpperCase();
        String normalizedDestination = (destination == null || destination.isBlank()) ? null : destination.trim().toUpperCase();

        Stream<Flight> stream = flightRepository
                .searchFlights(normalizedOrigin, normalizedDestination, statusFilter)
                .stream()
                .sorted(comparator);

        if (limit != null) {
            stream = stream.limit(limit);
        }

        return stream.toList();
    }


    public TimetablePage timeTable( int page, int size, String origin, String destination, String status){

        if( page < 0){
            throw new IllegalArgumentException("Page must be at least 0!");
        }

        if(size < 1 || size > MAX_PAGE_SIZE ){
            throw new IllegalArgumentException("Size must be between 1 and " + MAX_PAGE_SIZE);
        }

        Pageable pageable = PageRequest.of(page, size, Sort.by("departureTime", "id"));

        Page<Flight> result = flightRepository.findTimetable(
                normalizeCode(origin),
                normalizeCode(destination),
                parseStatus(status),
                pageable);

        return new TimetablePage(
                result.getContent(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages());


    }

    public void validateRoute( NewFlight request){

        String origin = request.origin().toUpperCase();
        String destination = request.destination().toUpperCase();

        if(origin.equals(destination)){
            throw new InvalidFlightException("Origin and destination must be different!");
        }

        if (airportRepository.findById(origin).isEmpty()) {
            throw new InvalidFlightException("Unknown origin airport: " + origin);
        }

        if (airportRepository.findById(destination).isEmpty()) {
            throw new InvalidFlightException("Unknown destination airport: " + destination);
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


    @Transactional
    public Optional<Flight> replace(int id, NewFlight request) {

        validateRoute(request);

        ensureUniqueFlightNumber(request.flightNumber(), id);

        return flightRepository.findByIdForUpdate(id).map(existing -> {
            long booked = bookingRepository.countByFlightIdAndStatus(id, BookingStatus.CONFIRMED);
            if (request.totalSeats() < booked) {
                throw new ConflictException("Flight " + id + " has " + booked
                        + " confirmed bookings and cannot have " + request.totalSeats() + " seats.");
            }

            existing.setFlightNumber(request.flightNumber());
            existing.setOrigin(request.origin());
            existing.setDestination(request.destination());
            existing.setDepartureTime(request.departureTime());
            existing.setTotalSeats(request.totalSeats());

            Flight saved = flightRepository.save(existing);

            bookingService.fillFreeSeats(saved);
            return saved;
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

    public Optional<Flight> delete(int id) {

        if (id <= 0) {
            return Optional.empty();
        }

        return flightRepository.findById(id).map(existing -> {
            if (bookingRepository.existsByFlightId(id)) {
                throw new ConflictException("Flight " + id + " has bookings and cannot be deleted.");
            }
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

    private FlightStatus parseStatus( String status){

        if(status == null){
            return null;
        }
        try{
            return FlightStatus.valueOf(status);
        }catch(IllegalArgumentException e){
            throw new IllegalArgumentException("Invalid status!");
        }

    }

    private String normalizeCode(String code){

        if(code==null || code.isBlank()){
            return null;
        }
        return code.trim().toUpperCase();
    }

}
