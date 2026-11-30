package airline.service;

import airline.model.Passenger;
import airline.repository.PassengerRepository;
import airline.dto.PassengerRequest;
import airline.dto.PassengerResponse;


import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class PassengerService {

    private final PassengerRepository passengerRepository;

    public PassengerService( PassengerRepository passengerRepository){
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


    public PassengerResponse create(PassengerRequest request) {
        Passenger saved = passengerRepository.save(request);
        return toResponse(saved);
    }



    public List<PassengerResponse> all() {

        return passengerRepository.findAll().stream().sorted(Comparator.comparingInt(Passenger::id)).map(this::toResponse).toList();

    }


    public Optional<PassengerResponse> byID(int id) {

        if (id <= 0) {
            throw new IllegalArgumentException("Must be at least 1");
        }

        return Optional.ofNullable(passengerRepository.findById(id)).map(this::toResponse);
    }


    public Optional<PassengerResponse> replace(int id, PassengerRequest request) {

        return Optional.ofNullable( passengerRepository.update(id,request)).map(this::toResponse);
    }


    public Optional<PassengerResponse> delete(int id) {

        if( id <= 0){
            return Optional.empty();
        }

        return Optional.ofNullable( passengerRepository.remove(id)).map(this::toResponse);
    }



}
