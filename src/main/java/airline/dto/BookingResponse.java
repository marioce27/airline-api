package airline.dto;

import airline.fare.FareType;
import airline.model.Booking;
import airline.model.BookingStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BookingResponse(int id,
                              int flightId,
                              int passengerId,
                              BookingStatus status,
                              BigDecimal priceEur,
                              LocalDateTime bookedAt,
                              FareType fare) {

    public static BookingResponse from(Booking booking) {
        return new BookingResponse(
                booking.getId(),
                booking.getFlight().getId(),
                booking.getPassenger().getId(),
                booking.getStatus(),
                booking.getPriceEur(),
                booking.getBookedAt(),
                booking.getFare());
    }
}
