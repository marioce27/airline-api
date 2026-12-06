package airline.model;


import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "luggage")
public class Luggage {


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;


    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @Column(name = "weight_kg", nullable = false)
    private int weightKg;

    @Column(name = "fee_eur" ,nullable = false, precision = 10, scale = 2)
    private BigDecimal feeEur;


    protected Luggage() {}

    public Luggage(
            Booking booking,
            int weightKg,
            BigDecimal feeEur
                    ){
        this.booking = booking;
        this.weightKg = weightKg;
        this.feeEur = feeEur;
    }


    public Integer getId(){ return id; }
    public Booking getBooking(){ return booking; }
    public int getWeightKg(){ return weightKg; }
    public BigDecimal getFeeEur(){ return feeEur;}


}

