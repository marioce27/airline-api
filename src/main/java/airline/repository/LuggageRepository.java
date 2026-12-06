package airline.repository;

import airline.model.Luggage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LuggageRepository extends JpaRepository<Luggage, Integer> {

    List<Luggage> findByBookingIdOrderByIdAsc(Integer bookingId);
}