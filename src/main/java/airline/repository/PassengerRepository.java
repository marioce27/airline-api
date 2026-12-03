package airline.repository;

import airline.model.Passenger;
import airline.dto.PassengerRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PassengerRepository extends JpaRepository<Passenger,Integer >{ }
