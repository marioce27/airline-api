package airline.service;

import airline.dto.LuggageSummary;
import airline.dto.Manifest;
import airline.dto.ManifestEntry;
import airline.exception.NotFoundException;
import airline.model.Booking;
import airline.model.BookingStatus;
import airline.model.Flight;
import airline.model.Luggage;
import airline.model.Passenger;
import airline.repository.BookingRepository;
import airline.repository.FlightRepository;
import airline.repository.LuggageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ManifestService {

    private final FlightRepository flightRepository;
    private final BookingRepository bookingRepository;
    private final LuggageRepository luggageRepository;

    public ManifestService(FlightRepository flightRepository,
                           BookingRepository bookingRepository,
                           LuggageRepository luggageRepository) {
        this.flightRepository = flightRepository;
        this.bookingRepository = bookingRepository;
        this.luggageRepository = luggageRepository;
    }

    @Transactional(readOnly = true)
    public Manifest manifest(Integer flightId) {
        // trip 1
        Flight flight = flightRepository.findById(flightId)
                .orElseThrow(() -> new NotFoundException("There is no flight with this id: " + flightId));

        // trip 2: bookings with passengers already loaded
        List<Booking> bookings = bookingRepository.findForManifest(flightId, BookingStatus.CONFIRMED);

        // trip 3: luggage numbers for all bookings at once
        Map<Integer, LuggageSummary> luggageByBooking = new HashMap<>();
        for (LuggageSummary summary : luggageRepository.summarizeByFlight(flightId)) {
            luggageByBooking.put(summary.bookingId(), summary);
        }

        // no more database trips from here: just Java
        List<ManifestEntry> entries = new ArrayList<>();
        for (Booking booking : bookings) {
            Passenger p = booking.getPassenger();               // already loaded
            LuggageSummary luggage = luggageByBooking.get(booking.getId());

            long pieces = 0;
            long weight = 0;
            if (luggage != null) {                               // no luggage  -> not in the map
                pieces = luggage.pieces();
                weight = luggage.weightKg();
            }

            entries.add(new ManifestEntry(
                    booking.getId(), p.getId(), p.getFirstName(), p.getLastName(),
                    p.getPassportMasked(), pieces, weight));
        }

        return new Manifest(flight.getId(), flight.getFlightNumber(), flight.getOrigin(),
                flight.getDestination(), flight.getDepartureTime(), entries.size(), entries);
    }
}