package airline.service;

import static org.assertj.core.api.Assertions.assertThat;

import airline.config.AirlineProperties;
import java.math.BigDecimal;

import airline.model.Luggage;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LuggageFeeTest {

    //two pretended airlines
    private final LuggageService standard = serviceWith(23, "8");
    private final LuggageService generous = serviceWith(30, "5");


    //test case to test Luggage service, we use a new Airline which we set ourselves with "new"
    private static LuggageService serviceWith( int freeKg, String feePerKg ){

        AirlineProperties settings =
                new AirlineProperties( "Test Air", "TIA", freeKg , new BigDecimal(feePerKg));

        return new LuggageService( null,null,settings);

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

        BigDecimal fee = standard.feeFor(alreadyKg, newKg);

        assertThat(fee).isEqualByComparingTo(expected);
    }

    @ParameterizedTest(name = "with 30 kg free: {0} kg already + {1} kg new costs {2} EUR")
    @CsvSource({
            "20, 10, 0",     // exactly 30 → free
            "30, 5,  25"     // 5 kilos × 5 EUR
    })
    void otherSettingsGiveOtherFees(int alreadyKg, int newKg, BigDecimal expected) {
        BigDecimal fee = generous.feeFor(alreadyKg, newKg);

        assertThat(fee).isEqualByComparingTo(expected);
    }






}