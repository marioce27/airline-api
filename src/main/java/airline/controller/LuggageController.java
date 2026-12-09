package airline.controller;

import airline.dto.LuggageList;
import airline.dto.LuggageResponse;
import airline.dto.NewLuggage;
import airline.service.LuggageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Luggage")
@RestController
@RequestMapping("/api/bookings/{bookingId}/luggage")
public class LuggageController {

    private final LuggageService luggageService;

    public LuggageController(LuggageService luggageService) {
        this.luggageService = luggageService;
    }

    @Operation(summary = "Check in a piece of luggage; the fee is calculated")
    @PostMapping
    public ResponseEntity<LuggageResponse> checkIn(@PathVariable Integer bookingId,
                                                   @Valid @RequestBody NewLuggage request) {
        LuggageResponse piece = luggageService.checkIn(bookingId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(piece);
    }

    @Operation(summary = "All luggage of a booking with totals")
    @GetMapping
    public LuggageList list(@PathVariable Integer bookingId) {
        return luggageService.forBooking(bookingId);
    }
}