package airline.service;

import airline.dto.FlightBookingStats;
import airline.dto.FlightLuggageFees;
import airline.dto.SalesReportEntry;
import airline.model.BookingStatus;
import airline.repository.FlightRepository;
import airline.repository.LuggageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReportService {

    private final FlightRepository flightRepository;
    private final LuggageRepository luggageRepository;

    public ReportService(FlightRepository flightRepository, LuggageRepository luggageRepository) {
        this.flightRepository = flightRepository;
        this.luggageRepository = luggageRepository;
    }

    @Transactional(readOnly = true)
    public List<SalesReportEntry> salesReport() {
        // query 1
        List<FlightBookingStats> stats = flightRepository.bookingStatsPerFlight(
                BookingStatus.CONFIRMED, BookingStatus.STANDBY);

        // query 2 → into a map, by flight id
        Map<Integer, BigDecimal> feesByFlight = new HashMap<>();
        for (FlightLuggageFees fees : luggageRepository.luggageFeesPerFlight(BookingStatus.CONFIRMED)) {
            feesByFlight.put(fees.flightId(), fees.luggageFeesEur());
        }

        // merge: one pass, one lookup per flight
        List<SalesReportEntry> report = new ArrayList<>();
        for (FlightBookingStats s : stats) {
            BigDecimal revenue = s.ticketRevenueEur() == null ? BigDecimal.ZERO : s.ticketRevenueEur();
            BigDecimal fees = feesByFlight.getOrDefault(s.flightId(), BigDecimal.ZERO);

            report.add(new SalesReportEntry(
                    s.flightId(), s.flightNumber(), s.totalSeats(),
                    s.confirmedBookings(), s.standbyBookings(),
                    revenue, fees,
                    loadFactor(s.confirmedBookings(), s.totalSeats())));
        }

        // highest revenue first; equal revenue → flight number A to Z
        report.sort(Comparator.comparing(SalesReportEntry::ticketRevenueEur).reversed()
                .thenComparing(SalesReportEntry::flightNumber));

        return report;
    }

    int loadFactor(long confirmed, int totalSeats) {
        return BigDecimal.valueOf(confirmed * 100)
                .divide(BigDecimal.valueOf(totalSeats), 0, RoundingMode.HALF_UP)
                .intValue();
    }
}