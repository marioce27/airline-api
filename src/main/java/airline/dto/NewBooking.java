package airline.dto;

import airline.fare.FareType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record NewBooking(

        @NotNull(message = "Is required")
        Integer passengerId,

        @NotNull(message = "Is required!")
        @PositiveOrZero(message = "Must be positive or 0")
        BigDecimal priceEur,

        Boolean standby,

        FareType fare
) {

        public boolean wantsStandby(){
                return Boolean.TRUE.equals(standby);
        }
        public FareType chosenFare() {
                return fare == null ? FareType.ECONOMY : fare;
        }

}
