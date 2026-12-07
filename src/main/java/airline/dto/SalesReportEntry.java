package airline.dto;



//what the client will receive

import java.math.BigDecimal;

public record SalesReportEntry(

        Integer flightId,

        String flightNumber,

        int totalSeats,

        long confirmedBookings,

        long standbyBookings,

        BigDecimal ticketRevenueEur,

        BigDecimal luggageFeesEur,

        int loadFactorPercent
) {
}
