package airline.dto;

import java.math.BigDecimal;


//one line in query 1
public record FlightBookingStats(
        Integer flightId,
        String flightNumber,
        Integer totalSeats,
        Long confirmedBookings,
        Long standbyBookings,
        BigDecimal ticketRevenueEur
) {
}
