package airline.service;


import airline.dto.BookingResponse;
import airline.dto.NewBooking;
import airline.dto.SeatsResponse;
import airline.exception.ConflictException;
import airline.exception.NotFoundException;
import airline.model.*;
import airline.repository.BookingRepository;
import airline.repository.FlightRepository;
import airline.repository.PassengerRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class BookingService {

    private final FlightRepository flightRepository;
    private final PassengerRepository passengerRepository;
    private final BookingRepository bookingRepository;

    public BookingService(FlightRepository flightRepository,PassengerRepository passengerRepository, BookingRepository bookingRepository){
        this.flightRepository = flightRepository;
        this.passengerRepository = passengerRepository;
        this.bookingRepository = bookingRepository;
    }


    //creating a new booking request
    @Transactional
    public BookingResponse book(Integer flightId, NewBooking request) {

        //404s first
        Flight flight = flightRepository.findByIdForUpdate(flightId)
                .orElseThrow(() -> new NotFoundException("This flight doesn't exist ,id: " + flightId));

        Passenger passenger = passengerRepository.findById(request.passengerId()).
                orElseThrow(() -> new NotFoundException("This passenger doesn't exist, id: " + request.passengerId() ));

        //then 409s
        if( flight.getStatus() == FlightStatus.CANCELLED){
            throw new ConflictException("This flight " + flightId + " is cancelled.");
        }

        boolean alreadyBooked = bookingRepository.existsByFlightIdAndPassengerIdAndStatusIn(
                flightId, passenger.getId(), List.of(BookingStatus.CONFIRMED, BookingStatus.STANDBY));
        if (alreadyBooked) {
            throw new ConflictException("Passenger " + passenger.getId()
                    + " already has a booking on flight " + flightId + ".");
        }

        long bookedSeats = bookingRepository.countByFlightIdAndStatus(flightId, BookingStatus.CONFIRMED);
        if (bookedSeats >= flight.getTotalSeats()) {
            throw new ConflictException("Flight " + flightId + " is full: all "
                    + flight.getTotalSeats() + " seats are booked.");
        }

        Booking booking = new Booking(flight, passenger, request.priceEur(), LocalDateTime.now());
        return BookingResponse.from(bookingRepository.save(booking));

    }

    @Transactional
    public BookingResponse cancel(Integer id) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("There is no booking with this id: " + id));

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new ConflictException("Booking " + id + " is already cancelled.");
        }

        booking.cancel();      // no save needed: dirty checking writes it at commit
        return BookingResponse.from(booking);

    }


    //finding a booking by its id
    public BookingResponse findById(Integer id){

        Booking booking = bookingRepository.findById(id)
                .orElseThrow(()-> new NotFoundException("There is no booking with this id: "+ id));

        return BookingResponse.from(booking);
    }


    //return bookings per flight
    public List<BookingResponse> forFlight (Integer flightId ){

        if( !flightRepository.existsById(flightId)){
            throw new NotFoundException("There is no flight with this id: " + flightId);
        }

        return toResponses(bookingRepository.findByFlightIdOrderByIdAsc(flightId));
    }


    public List<BookingResponse> forPassenger(Integer passengerId) {
        if (!passengerRepository.existsById(passengerId)) {
            throw new NotFoundException("There is no passenger with this id: " + passengerId);
        }
        return toResponses(bookingRepository.findByPassengerIdOrderByIdAsc(passengerId));
    }

    private List<BookingResponse> toResponses(List<Booking> bookings) {
        List<BookingResponse> result = new ArrayList<>();
        for (Booking booking : bookings) {
            result.add(BookingResponse.from(booking));
        }
        return result;
    }

    public SeatsResponse seats(Integer flightId) {

        Flight flight = flightRepository.findById(flightId)
                .orElseThrow(() -> new NotFoundException("There is no flight with this id: " + flightId));

        long booked = bookingRepository.countByFlightIdAndStatus(flightId, BookingStatus.CONFIRMED);

        return new SeatsResponse(flightId, flight.getTotalSeats(), booked, flight.getTotalSeats() - booked);
    }





}
