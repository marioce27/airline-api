package airline.controller;

import airline.dto.PassengerRequest;
import airline.dto.PassengerResponse;
import airline.exception.NotFoundException;
import airline.service.PassengerService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api")
public class PassengerController {




    private final PassengerService passengerService;

    public PassengerController(PassengerService passengerService) {
        this.passengerService = passengerService;
    }


    @PostMapping("/passengers")
    public ResponseEntity<PassengerResponse> create(@Valid @RequestBody PassengerRequest request) {

            PassengerResponse saved = passengerService.create(request);
            URI location = URI.create("/api/passengers/" + saved.id());
            return ResponseEntity.created(location).body(saved);

    }


    @GetMapping("/passengers")
    public List<PassengerResponse> passengers() {
        return passengerService.all();
    }

    @GetMapping("/passengers/{id}")
    public PassengerResponse byID(@PathVariable int id) {

        return passengerService.byID(id).orElseThrow(() -> new NotFoundException("There is no passenger with this id: "+ id));
    }

    @PutMapping("/passengers/{id}")
    public PassengerResponse replace(@PathVariable int id, @Valid @RequestBody PassengerRequest request) {

            return passengerService.replace(id, request).orElseThrow(() -> new NotFoundException("There is no passenger with this id: " + id ));

    }

    @DeleteMapping("/passengers/{id}")
    public ResponseEntity<Void> delete(@PathVariable int id) {

        passengerService.delete(id).orElseThrow(() -> new NotFoundException("There is no passenger with this id: " + id));


        return ResponseEntity.noContent().build();
    }
}