package airline.repository;

import static org.assertj.core.api.Assertions.assertThat;

import airline.model.Flight;
import airline.model.FlightStatus;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.Optional;

@DataJpaTest
class FlightRepositoryTest {

    private static final Sort TIMETABLE_ORDER = Sort.by("departureTime", "id");


    @Autowired
    private FlightRepository flights;

    //helper to save Flights

    private Flight saveFlight(String number, String origin, String destination,
                              LocalDateTime departure, FlightStatus status) {
        return flights.save(new Flight(number, origin, destination, departure, 120, status));
    }

    // helpers to save flights
    private void saveThreeMoreFlights() {
        saveFlight("TS901", "TIA", "VIE", LocalDateTime.of(2030, 1, 3, 8, 0), FlightStatus.SCHEDULED);
        saveFlight("TS902", "VIE", "HEL", LocalDateTime.of(2030, 1, 1, 8, 0), FlightStatus.SCHEDULED);
        saveFlight("TS903", "HEL", "TIA", LocalDateTime.of(2030, 1, 2, 8, 0), FlightStatus.SCHEDULED);
    }

    //search filters

    @Test
    void searchByOriginFindsOnlyFlightsFromThatAirport() {

        saveFlight("TS901", "TIA", "VIE", LocalDateTime.of(2030, 1, 1, 8, 0), FlightStatus.SCHEDULED);
        saveFlight("TS902", "TIA", "HEL", LocalDateTime.of(2030, 1, 1, 9, 0), FlightStatus.SCHEDULED);
        saveFlight("TS903", "VIE", "HEL", LocalDateTime.of(2030, 1, 1, 10, 0), FlightStatus.SCHEDULED);

        List<Flight> result = flights.searchFlights("TIA", null, null);

        assertThat(result).extracting(Flight::getFlightNumber).contains("TS901", "TS902");
        assertThat(result).extracting(Flight::getFlightNumber).doesNotContain("TS903");
        assertThat(result).allSatisfy(f -> assertThat(f.getOrigin()).isEqualTo("TIA"));
    }

    @Test
    void searchByDestinationFindsOnlyFlightsToThatAirport() {

        saveFlight("TS901", "TIA", "HEL", LocalDateTime.of(2030, 1, 1, 8, 0), FlightStatus.SCHEDULED);
        saveFlight("TS902", "TIA", "VIE", LocalDateTime.of(2030, 1, 1, 9, 0), FlightStatus.SCHEDULED);

        List<Flight> result = flights.searchFlights(null, "HEL", null);

        assertThat(result).extracting(Flight::getFlightNumber).contains("TS901");
        assertThat(result).extracting(Flight::getFlightNumber).doesNotContain("TS902");
        assertThat(result).allSatisfy(f -> assertThat(f.getDestination()).isEqualTo("HEL"));
    }

    @Test
    void searchByStatusFindsOnlyFlightsWithThatStatus() {

        saveFlight("TS901", "TIA", "VIE", LocalDateTime.of(2030, 1, 1, 8, 0), FlightStatus.CANCELLED);
        saveFlight("TS902", "TIA", "VIE", LocalDateTime.of(2030, 1, 1, 9, 0), FlightStatus.SCHEDULED);

        List<Flight> result = flights.searchFlights(null, null, FlightStatus.CANCELLED);

        assertThat(result).extracting(Flight::getFlightNumber).contains("TS901");
        assertThat(result).extracting(Flight::getFlightNumber).doesNotContain("TS902");
        assertThat(result).allSatisfy(f -> assertThat(f.getStatus()).isEqualTo(FlightStatus.CANCELLED));
    }

    //test result if its sorted by teparture time
    @Test
    void theTimetableIsSortedByDepartureTimeEarliestFirst() {

        saveThreeMoreFlights();

        Page<Flight> page = flights.findTimetable(null, null, null, PageRequest.of(0, 100, TIMETABLE_ORDER));

        assertThat(page.getContent()).hasSizeGreaterThan(2);
        assertThat(page.getContent()).extracting(Flight::getDepartureTime).isSorted();
        assertThat(page.getContent()).extracting(Flight::getFlightNumber)
                .containsSubsequence("TS902", "TS903", "TS901");
    }


    // test a page holds exactly "size" rows
    @Test
    void aPageHoldsExactlyItsSize() {

        saveThreeMoreFlights();

        Page<Flight> page = flights.findTimetable(null, null, null, PageRequest.of(0, 2, TIMETABLE_ORDER));

        assertThat(page.getContent()).hasSize(2);
        assertThat(page.getSize()).isEqualTo(2);
    }



    //test a second page is really a second page
    @Test
    void theSecondPageContinuesWhereTheFirstEnded() {

        saveThreeMoreFlights();

        List<Flight> all = flights.findTimetable(null, null, null,
                PageRequest.of(0, 100, TIMETABLE_ORDER)).getContent();

        Page<Flight> second = flights.findTimetable(null, null, null, PageRequest.of(1, 2, TIMETABLE_ORDER));

        assertThat(second.getNumber()).isEqualTo(1);
        assertThat(second.getContent()).extracting(Flight::getId)
                .containsExactly(all.get(2).getId(), all.get(3).getId());
    }


    //test total count is right
    @Test
    void aPageReportsTheTotalNumberOfRows() {

        saveThreeMoreFlights();

        int allRows = flights.findAll().size();

        Page<Flight> page = flights.findTimetable(null, null, null, PageRequest.of(0, 2, TIMETABLE_ORDER));

        assertThat(page.getTotalElements()).isEqualTo(allRows);
        assertThat(page.getTotalPages()).isEqualTo((allRows + 1) / 2);
    }

    //test a flight that exist is found
    @Test
    void aFlightIsFoundByItsNumber() {

        Flight saved = saveFlight("TS901", "TIA", "VIE",
                LocalDateTime.of(2030, 1, 1, 8, 0), FlightStatus.SCHEDULED);

        Optional<Flight> found = flights.findByFlightNumber("TS901");

        assertThat(found).isPresent();
        assertThat(found.get().getId()).isEqualTo(saved.getId());
        assertThat(found.get().getFlightNumber()).isEqualTo("TS901");
    }


    //test a number that doesnt exist finds nothing
    @Test
    void anUnknownFlightNumberFindsNothing() {

        saveFlight("TS901", "TIA", "VIE", LocalDateTime.of(2030, 1, 1, 8, 0), FlightStatus.SCHEDULED);

        Optional<Flight> found = flights.findByFlightNumber("ZZ999");

        assertThat(found).isEmpty();
    }




}