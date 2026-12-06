package com.smartcrop.prices;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "market_prices", indexes = {
        @Index(name = "idx_price_commodity_date", columnList = "commodity, arrival_date"),
        @Index(name = "idx_price_state_district", columnList = "state, district")
})
@Getter
@Setter
@NoArgsConstructor
public class MarketPrice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String commodity;

    @Column(length = 60)
    private String state;

    @Column(length = 60)
    private String district;

    @Column(length = 150)
    private String market;

    @Column(length = 100)
    private String variety;

    @Column(length = 60)
    private String grade;

    @Column(name = "arrival_date", nullable = false)
    private LocalDate arrivalDate;

    @Column(name = "min_price")
    private Double minPrice;

    @Column(name = "max_price")
    private Double maxPrice;

    @Column(name = "modal_price", nullable = false)
    private double modalPrice;

    @Column(name = "fetched_at", nullable = false)
    private Instant fetchedAt;
}
