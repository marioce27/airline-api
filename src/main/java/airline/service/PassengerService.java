package airline.service;

import airline.exception.ConflictException;
import airline.exception.InvalidPassengerException;
import airline.model.Passenger;
import airline.repository.BookingRepository;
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
import java.util.InvalidPropertiesFormatException;
import java.util.List;
import java.util.Optional;

@Service
public class PassengerService {

    private final PassengerRepository passengerRepository;
    private static final String EMAIL_REGEX = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$";
    private static final String PASSPORT_REGEX = "[A-Z0-9]{6,12}";
    private final BookingRepository bookingRepository;

    public PassengerService( PassengerRepository passengerRepository, BookingRepository bookingRepository){
        this.passengerRepository = passengerRepository;
        this.bookingRepository = bookingRepository;
    }

    private PassengerResponse toResponse(Passenger passenger) {
        return new PassengerResponse(
                passenger.getId(),
                passenger.getFirstName(),
                passenger.getLastName(),
                passenger.getEmail(),
                maskPassport(passenger.getPassportNumber())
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



    private void validatePassenger(PassengerRequest request){

        //FirstName
        if(request.firstName() == null || request.firstName().isBlank()){
            throw new InvalidPassengerException("First name is required!");
        }
        if(request.firstName().trim().length() > 50 ){
            throw new InvalidPassengerException("First name must be no more than 50 characters!");
        }

        //Last name
        if(request.lastName() == null || request.lastName().isBlank()){
            throw new InvalidPassengerException("Last name is required!");
        }
        if(request.lastName().trim().length() > 50){
            throw new InvalidPassengerException("Last name must be no more than 50 characters!");
        }

        //email
        if(request.email() == null || request.email().isBlank()){
            throw new InvalidPassengerException("Email is required");
        }
        if(!request.email().trim().matches(EMAIL_REGEX)){
            throw new InvalidPassengerException("Email is Invalid!");
        }

        //passport
        if(request.passportNumber() == null || request.passportNumber().isBlank()){
            throw new InvalidPassengerException("Passport is Required!");
        }
        if(!request.passportNumber().trim().matches(PASSPORT_REGEX)){
            throw new InvalidPassengerException("Passport is Invalid");
        }


    }


    public PassengerResponse create(PassengerRequest request) {

        validatePassenger(request);

        Passenger passenger = new Passenger(
                request.firstName().trim(),
                request.lastName().trim(),
                request.email().trim(),
                request.passportNumber().trim()
        );

        Passenger saved = passengerRepository.save(passenger);
        return toResponse(saved);

    }



    public List<PassengerResponse> all() {

        return passengerRepository.findAll().stream().sorted(Comparator.comparingInt(Passenger::getId)).map(this::toResponse).toList();

    }


    public Optional<PassengerResponse> byID(int id) {

        if (id <= 0) {
            throw new IllegalArgumentException("Must be at least 1");
        }

        return passengerRepository.findById(id).map(this::toResponse);
    }


    public Optional<PassengerResponse> replace(int id, PassengerRequest request) {

        validatePassenger(request);

        return passengerRepository.findById(id).map(existing -> {
            existing.setFirstName(request.firstName().trim());
            existing.setLastName(request.lastName().trim());
            existing.setEmail(request.email().trim());
            existing.setPassportNumber(request.passportNumber().trim());
            Passenger saved = passengerRepository.save(existing);
            return toResponse(saved);
        });
    }


    public Optional<PassengerResponse> delete(int id) {

        if( id <= 0){
            return Optional.empty();
        }

        return passengerRepository.findById(id).map(existing -> {
            if (bookingRepository.existsByPassengerId(id)) {
                throw new ConflictException("Passenger " + id + " has bookings and cannot be deleted.");
            }
            PassengerResponse response = toResponse(existing);
            passengerRepository.delete(existing);
            return response;
        });

    }



}
