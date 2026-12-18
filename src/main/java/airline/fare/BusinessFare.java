package airline.fare;

import airline.config.AirlineProperties;

import java.math.BigDecimal;

public class BusinessFare implements Fare {

    @Override
    public int freeBaggageKg(AirlineProperties settings) {
        return settings.freeBaggageKg() * 2;
    }

    @Override
    public BigDecimal extraKgFeeEur(AirlineProperties settings) {
        return settings.extraKgFeeEur().divide(BigDecimal.valueOf(2));
    }


}
