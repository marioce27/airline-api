package airline.repository;

import airline.model.Booking;
import airline.model.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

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

}
