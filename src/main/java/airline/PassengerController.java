package airline;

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




    private final PassengerRepository passengerRepository;

    public PassengerController(PassengerRepository passengerRepository) {
        this.passengerRepository = passengerRepository;
    }


    private PassengerResponse toResponse(Passenger passenger) {
        return new PassengerResponse(
                passenger.id(),
                passenger.firstName(),
                passenger.lastName(),
                passenger.email(),
                maskPassport(passenger.passportNumber())
        );
    }


    //Creating a mask for the passport -> ******1234
    private String maskPassport(String passportNumber) {
        if (passportNumber == null || passportNumber.length() <= 4) {
            return passportNumber;
        }
        int starsCount = passportNumber.length() - 4;
        String stars = "*".repeat(starsCount);
        String lastFour = passportNumber.substring(starsCount);
        return stars + lastFour;
    }

    @PostMapping("/passengers")
    public ResponseEntity<PassengerResponse> create(@RequestBody PassengerRequest request) {
        Passenger saved = passengerRepository.save(request);
        URI location = URI.create("/api/passengers/" + saved.id());
        return ResponseEntity.created(location).body(toResponse(saved));
    }

    @GetMapping("/passengers")
    public List<PassengerResponse> passengers() {
        return passengerRepository.findAll().stream()
                .sorted(Comparator.comparingInt(Passenger::id)).map(this::toResponse).toList();
    }

    @GetMapping("/passengers/{id}")
    public PassengerResponse byID(@PathVariable int id) {

        if (id <= 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        Passenger found = passengerRepository.findById(id);

        if (found == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        return toResponse(found);
    }

    @PutMapping("/passengers/{id}")
    public PassengerResponse replace(@PathVariable int id, @RequestBody PassengerRequest request) {
        Passenger updated = passengerRepository.update(id, request);

        if (updated == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        return toResponse(updated);
    }

    @DeleteMapping("/passengers/{id}")
    public ResponseEntity<Void> delete(@PathVariable int id) {
        Passenger removed = passengerRepository.remove(id);

        if (removed == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        return ResponseEntity.noContent().build();
    }
}