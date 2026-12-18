package airline.fare;

import airline.config.AirlineProperties;
import java.math.BigDecimal;

public class EconomyFare implements Fare {

    @Override
    public int freeBaggageKg(AirlineProperties settings) {
        return settings.freeBaggageKg();
    }

    @Override
    public BigDecimal extraKgFeeEur(AirlineProperties settings) {
        return settings.extraKgFeeEur();
    }
}