package com.smartcrop.prices;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "price_fetch_log")
@Getter
@Setter
@NoArgsConstructor
public class PriceFetchLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    @Column(name = "run_trigger", length = 20)
    private String runTrigger;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "records_saved", nullable = false)
    private int recordsSaved;

    @Column(length = 1000)
    private String message;
}
