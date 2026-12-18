package airline.service;


import airline.config.AirlineProperties;
import airline.dto.LuggageList;
import airline.dto.LuggageResponse;
import airline.dto.NewLuggage;
import airline.exception.ConflictException;
import airline.exception.NotFoundException;
import airline.fare.Fare;
import airline.model.Booking;
import airline.model.BookingStatus;
import airline.model.Luggage;
import airline.repository.BookingRepository;
import airline.repository.LuggageRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class LuggageService {

    private static final int MAX_PIECES = 3;

    private final LuggageRepository luggageRepository;
    private final BookingRepository bookingRepository;
    private final AirlineProperties airlineProperties;


    public LuggageService( LuggageRepository luggageRepository, BookingRepository bookingRepository, AirlineProperties airlineProperties){
        this.luggageRepository = luggageRepository;
        this.bookingRepository = bookingRepository;
        this.airlineProperties= airlineProperties;
    }

    @Transactional
    public LuggageResponse checkIn(Integer bookingId, NewLuggage request) {

        // 404
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new NotFoundException("There is no booking with this id: " + bookingId));

        // 409s
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new ConflictException("Booking " + bookingId + " is " + booking.getStatus()
                    + " and cannot check in luggage.");
        }

        List<Luggage> pieces = luggageRepository.findByBookingIdOrderByIdAsc(bookingId);
        if (pieces.size() >= MAX_PIECES) {
            throw new ConflictException("Booking " + bookingId + " already has "
                    + MAX_PIECES + " pieces of luggage.");
        }

        // the fee
        int alreadyKg = totalWeight(pieces);
        int newKg = request.weightKg();

        BigDecimal fee = feeFor(booking.getFare().fare(), alreadyKg, newKg);

        Luggage saved = luggageRepository.save(new Luggage(booking, request.weightKg(), fee));

        return LuggageResponse.from(saved);
    }


    BigDecimal feeFor(Fare fare, int alreadyKg, int newKg) {
        int free = fare.freeBaggageKg(airlineProperties);
        int overBefore = Math.max(0, alreadyKg - free);
        int overAfter = Math.max(0, alreadyKg + newKg - free);
        int paidKg = overAfter - overBefore;
        return fare.extraKgFeeEur(airlineProperties).multiply(BigDecimal.valueOf(paidKg));
    }

    private int totalWeight(List<Luggage> pieces) {
        int total = 0;
        for (Luggage piece : pieces) {
            total += piece.getWeightKg();
        }
        return total;
    }

    public LuggageList forBooking(Integer bookingId) {

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new NotFoundException("There is no booking with this id: " + bookingId));

        List<Luggage> pieces = luggageRepository.findByBookingIdOrderByIdAsc(bookingId);

        List<LuggageResponse> items = new ArrayList<>();
        BigDecimal totalFee = BigDecimal.ZERO;
        for (Luggage piece : pieces) {
            items.add(LuggageResponse.from(piece));
            totalFee = totalFee.add(piece.getFeeEur());
        }

        int allowanceKg = booking.getFare().fare().freeBaggageKg(airlineProperties);


        return new LuggageList(bookingId, items, totalWeight(pieces), totalFee,
                allowanceKg);
    }





}
