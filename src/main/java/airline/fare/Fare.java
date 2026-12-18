package airline.fare;


import airline.config.AirlineProperties;

import java.math.BigDecimal;

//what does a fare says about a luggage?
public interface Fare {

    int freeBaggageKg(AirlineProperties settings);
    BigDecimal extraKgFeeEur(AirlineProperties settings);

}
