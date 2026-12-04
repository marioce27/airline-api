package airline.service;


import airline.dto.BookingResponse;
import airline.dto.NewBooking;
import airline.exception.NotFoundException;
import airline.model.Booking;
import airline.model.BookingStatus;
import airline.model.Flight;
import airline.model.Passenger;
import airline.repository.BookingRepository;
import airline.repository.FlightRepository;
import airline.repository.PassengerRepository;
import jakarta.transaction.Transactional;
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

        Flight flight = flightRepository.findById(flightId)
                .orElseThrow(() -> new NotFoundException("There is no flight with this id: " + flightId));

        Passenger passenger = passengerRepository.findById(request.passengerId())
                .orElseThrow(() -> new NotFoundException("There is no passenger with this id: " + request.passengerId()));

        Booking booking = new Booking(flight, passenger, request.priceEur(), LocalDateTime.now());

        Booking saved = bookingRepository.save(booking);

        return BookingResponse.from(saved);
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



}
