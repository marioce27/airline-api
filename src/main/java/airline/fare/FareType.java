package airline.fare;

public enum FareType {

    ECONOMY(new EconomyFare()),
    BUSINESS(new BusinessFare());

    private final Fare fare;

    FareType(Fare fare){
        this.fare = fare;
    }

    public Fare fare(){
        return fare;
    }
}
