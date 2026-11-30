package airline.repository;

import airline.model.Passenger;
import airline.dto.PassengerRequest;


import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Repository
public class InMemoryPassengerRepository implements PassengerRepository {


    private final AtomicInteger lastId = new AtomicInteger(0);

    private final Map<Integer, Passenger> passengerById = new ConcurrentHashMap<>();


    //List all existing passengers
    @Override
    public List<Passenger> findAll(){

        List<Passenger> result = new ArrayList<>();

        for(Passenger passenger: passengerById.values()){
            result.add(passenger);
        }

        return result;
    }

    //return/find by id
    @Override
    public Passenger findById(int id){
        return passengerById.get(id);
    }


    // add&save new passengers
    @Override
    public Passenger save(PassengerRequest request){

        int id = lastId.incrementAndGet();

        Passenger passenger = new Passenger(id, request.firstName(), request.lastName(),  request.email(), request.passportNumber());

        passengerById.put(id, passenger);

        return passenger;
    }


    //update
    @Override
    public Passenger update(int id, PassengerRequest request){

        if(!passengerById.containsKey(id) ){
            return null;
        }

        Passenger existing = passengerById.get(id);
        if(existing == null){
            return null;
        }

        Passenger updated = new Passenger(id, request.firstName(), request.lastName(), request.email(), request.passportNumber());

        passengerById.put(id, updated);

        return updated;
    }

    @Override
    public Passenger remove(int id){
        return passengerById.remove(id);
    }


}
