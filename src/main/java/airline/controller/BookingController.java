package airline.controller;


import airline.dto.BookingResponse;
import airline.dto.NewBooking;
import airline.dto.SeatsResponse;
import airline.model.Booking;
import airline.service.BookingService;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController

@RequestMapping("/api")
public class BookingController {


    private final BookingService bookingService;

    public BookingController(BookingService bookingService){
        this.bookingService = bookingService;
    }


    @PostMapping("/flights/{flightId}/bookings")
    public ResponseEntity<BookingResponse> book(@PathVariable Integer flightId,
                                                @Valid @RequestBody NewBooking request){
        BookingResponse booking = bookingService.book(flightId,request);

        URI location = URI.create("/api/bookings/" + booking.id());

        return ResponseEntity.created(location).body(booking);
    }

    @PostMapping("/bookings/{id}/cancel")
    public BookingResponse cancel(@PathVariable Integer id) {
        return bookingService.cancel(id);
    }

    @GetMapping("/flights/{flightId}/seats")
    public SeatsResponse seats(@PathVariable Integer flightId) {
        return bookingService.seats(flightId);
    }



    @GetMapping("/bookings/{id}")
    public BookingResponse byId( @PathVariable Integer id){

        return bookingService.findById(id);

    }


    @GetMapping("/flights/{flightId}/bookings")
    public List<BookingResponse> forFlight( @PathVariable Integer flightId){

        return bookingService.forFlight(flightId);
    }

    @GetMapping("/passengers/{bookingId}/bookings")
    public List<BookingResponse> forPassenger(@PathVariable Integer bookingId){
        return bookingService.forPassenger(bookingId);
    }

    @GetMapping("/flights/{flightId}/standby")
    public List<BookingResponse> standby(@PathVariable Integer flightId){
        return bookingService.standbyList(flightId);
    }




}
