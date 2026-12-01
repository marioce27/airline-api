package airline.controller;

import airline.dto.PassengerRequest;
import airline.dto.PassengerResponse;
import airline.exception.InvalidPassengerException;
import airline.service.PassengerService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/api")
public class PassengerController {




    private final PassengerService passengerService;

    public PassengerController(PassengerService passengerService) {
        this.passengerService = passengerService;
    }


    @PostMapping("/passengers")
    public ResponseEntity<PassengerResponse> create(@RequestBody PassengerRequest request) {

        try {
            PassengerResponse saved = passengerService.create(request);
            URI location = URI.create("/api/passengers/" + saved.id());
            return ResponseEntity.created(location).body(saved);

        }catch(InvalidPassengerException ex){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        }

    }


    @GetMapping("/passengers")
    public List<PassengerResponse> passengers() {
        return passengerService.all();
    }

    @GetMapping("/passengers/{id}")
    public PassengerResponse byID(@PathVariable int id) {

        return passengerService.byID(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @PutMapping("/passengers/{id}")
    public PassengerResponse replace(@PathVariable int id, @RequestBody PassengerRequest request) {
        try {
            return passengerService.replace(id, request).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        }catch(InvalidPassengerException ex){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        }
    }

    @DeleteMapping("/passengers/{id}")
    public ResponseEntity<Void> delete(@PathVariable int id) {

        passengerService.delete(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));


        return ResponseEntity.noContent().build();
    }
}