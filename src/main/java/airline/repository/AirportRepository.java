package airline.repository;

import airline.model.Airport;
import airline.model.Flight;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AirportRepository extends JpaRepository<Airport,String> {

    List<Airport> findAllByOrderByCodeAsc();

}
