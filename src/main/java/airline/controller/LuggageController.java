package airline.controller;

import airline.dto.LuggageList;
import airline.dto.LuggageResponse;
import airline.dto.NewLuggage;
import airline.service.LuggageService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/bookings/{bookingId}/luggage")
public class LuggageController {

    private final LuggageService luggageService;

    public LuggageController(LuggageService luggageService) {
        this.luggageService = luggageService;
    }

    @PostMapping
    public ResponseEntity<LuggageResponse> checkIn(@PathVariable Integer bookingId,
                                                   @Valid @RequestBody NewLuggage request) {
        LuggageResponse piece = luggageService.checkIn(bookingId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(piece);
    }

    @GetMapping
    public LuggageList list(@PathVariable Integer bookingId) {
        return luggageService.forBooking(bookingId);
    }
}