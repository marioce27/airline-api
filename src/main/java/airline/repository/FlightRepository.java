package airline.repository;

import airline.dto.FlightBookingStats;
import airline.model.BookingStatus;
import airline.model.Flight;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import airline.model.FlightStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FlightRepository extends JpaRepository<Flight, Integer> {
    Optional<Flight> findByFlightNumber(String flightNumber);

    @Query("""
            SELECT f FROM Flight f
            WHERE (:origin IS NULL OR UPPER(f.origin) = :origin)
              AND (:destination IS NULL OR UPPER(f.destination) = :destination)
              AND (:status IS NULL OR f.status = :status)
            """)
    List<Flight> searchFlights(
            @Param("origin") String origin,
            @Param("destination") String destination,
            @Param("status") FlightStatus status
    );

    @Query("SELECT f FROM Flight f WHERE UPPER(f.origin) = :code ORDER BY f.departureTime, f.id")
    List<Flight> findByOriginIgnoreCase(@Param("code") String code);

    @Query(value = """
        SELECT f FROM Flight f
        WHERE (:origin IS NULL OR UPPER(f.origin) = :origin)
          AND (:destination IS NULL OR UPPER(f.destination) = :destination)
          AND (:status IS NULL OR f.status = :status)
        """,
            countQuery = """
        SELECT COUNT(f) FROM Flight f
        WHERE (:origin IS NULL OR UPPER(f.origin) = :origin)
          AND (:destination IS NULL OR UPPER(f.destination) = :destination)
          AND (:status IS NULL OR f.status = :status)
        """)
    Page<Flight> findTimetable(
            @Param("origin") String origin,
            @Param("destination") String destination,
            @Param("status") FlightStatus status,
            Pageable pageable
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT f FROM Flight f WHERE f.id = :id")
    Optional<Flight> findByIdForUpdate(@Param("id") Integer id);



    @Query("""
        SELECT new airline.dto.FlightBookingStats(
            f.id, f.flightNumber, f.totalSeats,
            SUM(CASE WHEN b.status = :confirmed THEN 1 ELSE 0 END),
            SUM(CASE WHEN b.status = :standby   THEN 1 ELSE 0 END),
            SUM(CASE WHEN b.status = :confirmed THEN b.priceEur END))
        FROM Flight f
        LEFT JOIN Booking b ON b.flight = f
        GROUP BY f.id, f.flightNumber, f.totalSeats
        """)
    List<FlightBookingStats> bookingStatsPerFlight(@Param("confirmed") BookingStatus confirmed,
                                                   @Param("standby") BookingStatus standby);

    List<Flight> findByStatus(FlightStatus status);
}