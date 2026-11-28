package airline;

import java.util.List;

public interface PassengerRepository {


    List<Passenger> findAll();
    Passenger findById(int id);
    Passenger save(PassengerRequest request);
    Passenger update(int id, PassengerRequest request);
    Passenger remove(int id);

}
