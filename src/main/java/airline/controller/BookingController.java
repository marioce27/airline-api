package airline.controller;


import airline.dto.BookingResponse;
import airline.dto.Manifest;
import airline.dto.NewBooking;
import airline.dto.SeatsResponse;
import airline.model.Booking;
import airline.service.BookingService;
import airline.service.ManifestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;


@Tag(name = "Bookings")
@RestController

@RequestMapping("/api")
public class BookingController {


    private final BookingService bookingService;
    private final ManifestService manifestService;

    public BookingController(BookingService bookingService, ManifestService manifestService){
        this.bookingService = bookingService;
        this.manifestService=manifestService;
    }

    @Operation(summary = "Book a flight; a full flight can put the passenger on standby")
    @PostMapping("/flights/{flightId}/bookings")
    public ResponseEntity<BookingResponse> book(@PathVariable Integer flightId,
                                                @Valid @RequestBody NewBooking request){
        BookingResponse booking = bookingService.book(flightId,request);

        URI location = URI.create("/api/bookings/" + booking.id());

        return ResponseEntity.created(location).body(booking);
    }

    @Operation(summary = "Get one booking")
    @PostMapping("/bookings/{id}/cancel")
    public BookingResponse cancel(@PathVariable Integer id) {
        return bookingService.cancel(id);
    }

    @Operation(summary = "All bookings of a flight")
    @GetMapping("/flights/{flightId}/seats")
    public SeatsResponse seats(@PathVariable Integer flightId) {
        return bookingService.seats(flightId);
    }


    @Operation(summary = "All bookings of a passenger")
    @GetMapping("/bookings/{id}")
    public BookingResponse byId( @PathVariable Integer id){

        return bookingService.findById(id);

    }

    @Operation(summary = "Cancel a booking; the first on standby moves up")
    @GetMapping("/flights/{flightId}/bookings")
    public List<BookingResponse> forFlight( @PathVariable Integer flightId){

        return bookingService.forFlight(flightId);
    }

    @Operation(summary = "Seats of a flight: booked, free and waiting")
    @GetMapping("/passengers/{bookingId}/bookings")
    public List<BookingResponse> forPassenger(@PathVariable Integer bookingId){
        return bookingService.forPassenger(bookingId);
    }

    @Operation(summary = "Standby list of a flight, in order")
    @GetMapping("/flights/{flightId}/standby")
    public List<BookingResponse> standby(@PathVariable Integer flightId){
        return bookingService.standbyList(flightId);
    }

    @Operation(summary ="Passenger manifest with luggage")
    @GetMapping("/flights/{flightId}/manifest")
    public Manifest manifest(@PathVariable Integer flightId) {
        return manifestService.manifest(flightId);
    }




}
