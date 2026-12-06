package airline.dto;

import airline.model.Luggage;
import java.math.BigDecimal;

public record LuggageResponse(Integer id, Integer bookingId, int weightKg, BigDecimal feeEur) {

    public static LuggageResponse from(Luggage luggage) {

        return new LuggageResponse(
                luggage.getId(),
                luggage.getBooking().getId(),
                luggage.getWeightKg(),
                luggage.getFeeEur());
    }
}