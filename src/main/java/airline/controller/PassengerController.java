package airline.controller;

import airline.dto.PassengerRequest;
import airline.dto.PassengerResponse;
import airline.exception.NotFoundException;
import airline.service.PassengerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;


@Tag(name = "Passengers", description = "Register and manage passengers; passports are always masked")
@RestController
@RequestMapping("/api")
public class PassengerController {




    private final PassengerService passengerService;

    public PassengerController(PassengerService passengerService) {
        this.passengerService = passengerService;
    }

    @Operation(summary = "Register a passenger")
    @PostMapping("/passengers")
    public ResponseEntity<PassengerResponse> create(@Valid @RequestBody PassengerRequest request) {

            PassengerResponse saved = passengerService.create(request);
            URI location = URI.create("/api/passengers/" + saved.id());
            return ResponseEntity.created(location).body(saved);

    }

    @Operation(summary = "List all passengers, ordered by id")
    @GetMapping("/passengers")
    public List<PassengerResponse> passengers() {
        return passengerService.all();
    }


    @Operation(summary = "Get one passenger by id, with the passport masked")
    @GetMapping("/passengers/{id}")
    public PassengerResponse byID(@PathVariable int id) {

        return passengerService.byID(id).orElseThrow(() -> new NotFoundException("There is no passenger with this id: "+ id));
    }

    @Operation(summary = "Replace a passenger's details")
    @PutMapping("/passengers/{id}")
    public PassengerResponse replace(@PathVariable int id, @Valid @RequestBody PassengerRequest request) {

            return passengerService.replace(id, request).orElseThrow(() -> new NotFoundException("There is no passenger with this id: " + id ));

    }

    @Operation(summary = "Delete a passenger who has no bookings")
    @DeleteMapping("/passengers/{id}")
    public ResponseEntity<Void> delete(@PathVariable int id) {

        passengerService.delete(id).orElseThrow(() -> new NotFoundException("There is no passenger with this id: " + id));


        return ResponseEntity.noContent().build();
    }
}