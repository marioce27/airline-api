package airline.service;

import static org.assertj.core.api.Assertions.assertThat;

import airline.config.AirlineProperties;
import airline.fare.FareType;
import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LuggageFeeTest {

    //two pretended airlines
    private final LuggageService standard = serviceWith(23, "8");
    private final LuggageService generous = serviceWith(30, "5");

    //test case to test Luggage service, we use a new Airline which we set ourselves with "new"
    private static LuggageService serviceWith(int freeKg, String feePerKg) {

        AirlineProperties settings =
                new AirlineProperties("Test Air", "TIA", freeKg, new BigDecimal(feePerKg));

        return new LuggageService(null, null, settings);
    }

    @ParameterizedTest(name = "{0} kg already + {1} kg new costs {2} EUROS")
    @CsvSource({
            "0,  20, 0",
            "20, 3,  0",
            "23, 1,  8",
            "20, 10, 56",
            "30, 5,  40",
            "0,  30, 56"
    })
    void feeWith23KgFreeAnd8EuroPerKilo(int alreadyKg, int newKg, BigDecimal expected) {

        BigDecimal fee = standard.feeFor(FareType.ECONOMY.fare(), alreadyKg, newKg);

        assertThat(fee).isEqualByComparingTo(expected);
    }

    @ParameterizedTest(name = "with 30 kg free: {0} kg already + {1} kg new costs {2} EUR")
    @CsvSource({
            "20, 10, 0",     // exactly 30 → free
            "30, 5,  25"     // 5 kilos × 5 EUR
    })
    void otherSettingsGiveOtherFees(int alreadyKg, int newKg, BigDecimal expected) {

        BigDecimal fee = generous.feeFor(FareType.ECONOMY.fare(), alreadyKg, newKg);

        assertThat(fee).isEqualByComparingTo(expected);
    }

    @Test
    void businessAllowanceIsDoubleAndFeeIsHalf() {
        // 32 kg already checked in (free, under 46), then 17 kg: total 49, 3 over, 3 x 4 EUR
        BigDecimal fee = standard.feeFor(FareType.BUSINESS.fare(), 32, 17);

        assertThat(fee).isEqualByComparingTo("12");
    }

    @Test
    void businessBagUpTo46KgIsFree() {
        assertThat(standard.feeFor(FareType.BUSINESS.fare(), 0, 46)).isEqualByComparingTo("0");
    }

    @Test
    void businessOneKgOverCostsFour() {
        assertThat(standard.feeFor(FareType.BUSINESS.fare(), 0, 47)).isEqualByComparingTo("4");
    }
}