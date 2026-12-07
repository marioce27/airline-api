package airline.repository;

import airline.dto.LuggageSummary;
import airline.model.Luggage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface LuggageRepository extends JpaRepository<Luggage, Integer> {

    List<Luggage> findByBookingIdOrderByIdAsc(Integer bookingId);

    @Query("""
        SELECT new airline.dto.LuggageSummary(l.booking.id, COUNT(l), SUM(l.weightKg))
        FROM Luggage l
        WHERE l.booking.flight.id = :flightId
        GROUP BY l.booking.id
        """)
    List<LuggageSummary> summarizeByFlight(@Param("flightId") Integer flightId);
}