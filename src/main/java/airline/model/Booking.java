package airline.model;


import airline.fare.FareType;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "bookings")
public class Booking {


    //id,flight,passenger, booking status, price eur, booked at
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "flight_id", nullable = false)
    private Flight flight;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "passenger_id", nullable = false)
    private Passenger passenger;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BookingStatus status;

    @Column(name = "price_eur", nullable = false, precision = 10, scale = 2)
    private BigDecimal priceEur;

    @Column(name = "booked_at", nullable = false)
    private LocalDateTime bookedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FareType fare;

    protected Booking() {
    }

    public Booking(Flight flight, Passenger passenger, BigDecimal priceEur, LocalDateTime bookedAt, BookingStatus status, FareType fare) {
        this.flight = flight;
        this.passenger = passenger;
        this.priceEur = priceEur;
        this.bookedAt = bookedAt;
        this.status = status;
        this.fare = fare;
    }

    public Integer getId() { return id; }
    public Flight getFlight() { return flight; }
    public Passenger getPassenger() { return passenger; }
    public BookingStatus getStatus() { return status; }
    public BigDecimal getPriceEur() { return priceEur; }
    public LocalDateTime getBookedAt() { return bookedAt; }
    public FareType getFare(){return fare;}

    public void cancel() {
        this.status = BookingStatus.CANCELLED;
    }

    public void confirm(){
        this.status = BookingStatus.CONFIRMED;
    }

}
