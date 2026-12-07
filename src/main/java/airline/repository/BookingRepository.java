package airline.repository;

import airline.model.Booking;
import airline.model.BookingStatus;
import airline.model.Flight;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Integer> {


    List<Booking> findByFlightIdOrderByIdAsc(Integer flightId);

    List<Booking> findByPassengerIdOrderByIdAsc(Integer passengerId);

    boolean existsByFlightIdAndPassengerIdAndStatusIn(
            Integer flightId,
            Integer passengerId,
            Collection<BookingStatus> statuses
    );

    long countByFlightIdAndStatus( Integer flightId,
                                   BookingStatus status);

    boolean existsByFlightId(Integer flightId);

    boolean existsByPassengerId(Integer passengerId);


    List<Booking> findByFlightIdAndStatusOrderByIdAsc(Integer flightId, BookingStatus status);

    Optional<Booking> findFirstByFlightIdAndStatusOrderByIdAsc(Integer flightId, BookingStatus status);


    Integer flight(Flight flight);

    @Query("""
        SELECT b FROM Booking b
        JOIN FETCH b.passenger p
        WHERE b.flight.id = :flightId AND b.status = :status
        ORDER BY p.lastName, p.firstName, b.id
        """)
    List<Booking> findForManifest(@Param("flightId") Integer flightId,
                                  @Param("status") BookingStatus status);
}
