package airline.service;


import airline.fare.FareType;
import airline.model.Passenger;
import airline.repository.BookingRepository;
import airline.repository.FlightRepository;
import airline.repository.PassengerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import airline.dto.BookingResponse;
import airline.dto.NewBooking;
import airline.model.Booking;
import airline.model.BookingStatus;
import airline.model.Flight;
import airline.model.FlightStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;

import airline.exception.ConflictException;
import airline.exception.NotFoundException;
import java.util.List;

@ExtendWith(MockitoExtension.class)
public class BookingServiceTest {


    private static final Integer FLIGHT_ID = 7;
    private static final Integer PASSENGER_ID = 3;
    private static final Integer BOOKING_ID = 11;

    @Mock
    private FlightRepository flights;

    @Mock
    private PassengerRepository passengers;

    @Mock
    private BookingRepository bookings;

    private BookingService service;
    private Passenger passenger;

    @BeforeEach
    void setUp() {
        service = new BookingService(flights, passengers, bookings);

        passenger = new Passenger("Arta", "Hoxha", "arta@mail.com", "AB1234567");

        ReflectionTestUtils.setField(passenger, "id", PASSENGER_ID);
    }

    private Flight flight(int totalSeats, FlightStatus status) {
        Flight flight = new Flight("AL310", "VIE", "HEL",
                LocalDateTime.of(2027, 3, 2, 9, 40), totalSeats, status);
        ReflectionTestUtils.setField(flight, "id", FLIGHT_ID);
        return flight;
    }

    private NewBooking request(boolean standby) {
        return request(standby, null);                 // no fare given
    }

    private NewBooking request(boolean standby, FareType fare) {
        return new NewBooking(PASSENGER_ID, new BigDecimal("129.50"), standby, fare);
    }

    //helpers to tell the mocks what to answer
    private void flightExists(Flight flight) {
        when(flights.findByIdForUpdate(FLIGHT_ID)).
                thenReturn(Optional.of(flight));
    }

    private void passengerExists() {
        when(passengers.findById(PASSENGER_ID)).
                thenReturn(Optional.of(passenger));
    }

    private void confirmedSeats(long count) {
        when(bookings.countByFlightIdAndStatus(FLIGHT_ID, BookingStatus.CONFIRMED)).
                thenReturn(count);
    }

    private void saveGivesBackWhatItGets() {
        when(bookings.save(any(Booking.class))).thenAnswer(call -> {
            Booking booking = call.getArgument(0);
            ReflectionTestUtils.setField(booking, "id", BOOKING_ID);   // what the database would do
            return booking;
        });
    }

    //the captor, helper that looks at what was saved
    private Booking theSavedBooking() {

        ArgumentCaptor<Booking> saved = ArgumentCaptor.forClass(Booking.class);

        verify(bookings).save(saved.capture());

        return saved.getValue();
    }

    //helper for bookings
    private Booking booking(Integer id, BookingStatus status) {
        Booking booking = new Booking(flight(3, FlightStatus.SCHEDULED), passenger,
                new BigDecimal("99.00"), LocalDateTime.now(), status, FareType.ECONOMY);
        ReflectionTestUtils.setField(booking, "id", id);
        return booking;
    }

    @Test
    void aFreeSeatGivesAConfirmedBookingThatIsSaved() {
        Flight flight = flight(3, FlightStatus.SCHEDULED);
        flightExists(flight);
        passengerExists();
        confirmedSeats(2);
        saveGivesBackWhatItGets();

        BookingResponse result = service.book(FLIGHT_ID, request(false));

        assertThat(result.status()).isEqualTo(BookingStatus.CONFIRMED);
        Booking saved = theSavedBooking();
        assertThat(saved.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(saved.getFlight()).isSameAs(flight);
        assertThat(saved.getPassenger()).isSameAs(passenger);
        assertThat(saved.getPriceEur()).isEqualByComparingTo("129.50");
    }

    //flight doesnt exist
    @Test
    void anUnknownFlightIsNotFoundAndNothingIsSaved() {

        when(flights.findByIdForUpdate(FLIGHT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.book(FLIGHT_ID, request(false)))
                .isInstanceOf(NotFoundException.class);

        verify(bookings, never()).save(any());
    }

    //passenger doesnt exist
    @Test
    void anUnknownPassengerIsNotFoundAndNothingIsSaved() {

        flightExists(flight(3, FlightStatus.SCHEDULED));

        when(passengers.findById(PASSENGER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.book(FLIGHT_ID, request(false)))
                .isInstanceOf(NotFoundException.class);

        verify(bookings, never()).save(any());
    }


    //flight is canceled
    @Test
    void aCancelledFlightTakesNoBookingAndNothingIsSaved() {
        flightExists(flight(3, FlightStatus.CANCELLED));
        passengerExists();

        assertThatThrownBy(() -> service.book(FLIGHT_ID, request(true)))
                .isInstanceOf(ConflictException.class);

        verify(bookings, never()).save(any());
    }

    //already has a booking
    @Test
    void aPassengerWhoAlreadyHasABookingCannotBookAgainAndNothingIsSaved() {

        flightExists(flight(3, FlightStatus.SCHEDULED));
        passengerExists();

        when(bookings.existsByFlightIdAndPassengerIdAndStatusIn(
                FLIGHT_ID, PASSENGER_ID, List.of(BookingStatus.CONFIRMED, BookingStatus.STANDBY)))
                .thenReturn(true);

        assertThatThrownBy(() -> service.book(FLIGHT_ID, request(false)))
                .isInstanceOf(ConflictException.class);

        verify(bookings, never()).save(any());
    }

    //full and no standby
    @Test
    void aFullFlightWithoutStandbyIsRefusedAndNothingIsSaved() {
        flightExists(flight(3, FlightStatus.SCHEDULED));
        passengerExists();
        confirmedSeats(3);

        assertThatThrownBy(() -> service.book(FLIGHT_ID, request(false)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("full");

        verify(bookings, never()).save(any());
    }

    //cancelling a confirmed booking
    @Test
    void cancellingAConfirmedBookingMakesItCancelledUnderTheFlightLock() {

        Booking booking = booking(BOOKING_ID, BookingStatus.CONFIRMED);
        when(bookings.findById(BOOKING_ID)).thenReturn(Optional.of(booking));

        BookingResponse result = service.cancel(BOOKING_ID);

        assertThat(result.status()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        verify(flights).findByIdForUpdate(FLIGHT_ID);
    }


    //the first of the standbuy line moves up
    @Test
    void cancellingAConfirmedBookingMovesTheFirstOfTheStandbyListUp() {


        Booking booking = booking(BOOKING_ID, BookingStatus.CONFIRMED);
        Booking waiting = booking(12, BookingStatus.STANDBY);

        when(bookings.findById(BOOKING_ID)).thenReturn(Optional.of(booking));
        when(bookings.findFirstByFlightIdAndStatusOrderByIdAsc(FLIGHT_ID, BookingStatus.STANDBY))
                .thenReturn(Optional.of(waiting));

        service.cancel(BOOKING_ID);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(waiting.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
    }


    //cancelling a standby booking moves nobody
    @Test
    void cancellingAStandbyBookingMovesNobodyUp() {

        Booking booking = booking(BOOKING_ID, BookingStatus.STANDBY);
        when(bookings.findById(BOOKING_ID)).thenReturn(Optional.of(booking));

        service.cancel(BOOKING_ID);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        verify(bookings, never()).findFirstByFlightIdAndStatusOrderByIdAsc(any(), any());
    }

    //already canceled
    @Test
    void cancellingABookingThatIsAlreadyCancelledIsRefused() {

        Booking booking = booking(BOOKING_ID, BookingStatus.CANCELLED);
        when(bookings.findById(BOOKING_ID)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> service.cancel(BOOKING_ID))
                .isInstanceOf(ConflictException.class);

        verify(flights, never()).findByIdForUpdate(any());
    }

    //unknown booking
    @Test
    void cancellingAnUnknownBookingIsNotFound() {

        when(bookings.findById(BOOKING_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.cancel(BOOKING_ID))
                .isInstanceOf(NotFoundException.class);

        verify(flights, never()).findByIdForUpdate(any());
    }

    @Test
    void aBookingWithoutAFareIsEconomy() {
        flightExists(flight(3, FlightStatus.SCHEDULED));
        passengerExists();
        confirmedSeats(0);
        saveGivesBackWhatItGets();

        BookingResponse result = service.book(FLIGHT_ID, request(false));   // no fare

        assertThat(result.fare()).isEqualTo(FareType.ECONOMY);
        assertThat(theSavedBooking().getFare()).isEqualTo(FareType.ECONOMY);
    }

    @Test
    void aBusinessFareIsKeptOnTheBooking() {
        flightExists(flight(3, FlightStatus.SCHEDULED));
        passengerExists();
        confirmedSeats(0);
        saveGivesBackWhatItGets();

        BookingResponse result = service.book(FLIGHT_ID, request(false, FareType.BUSINESS));

        assertThat(result.fare()).isEqualTo(FareType.BUSINESS);
        assertThat(theSavedBooking().getFare()).isEqualTo(FareType.BUSINESS);
    }




}
