package com.smartcrop.crop;

import com.smartcrop.scoring.CropCsv;
import com.smartcrop.scoring.CropProfile;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "crops")
@Getter
@Setter
@NoArgsConstructor
public class Crop {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(name = "marathi_name", length = 100)
    private String marathiName;

    @Column(name = "ideal_soils", nullable = false, length = 200)
    private String idealSoils;

    @Column(name = "ok_soils", nullable = false, length = 200)
    private String okSoils;

    @Column(nullable = false, length = 100)
    private String seasons;

    @Column(name = "temp_min", nullable = false)
    private double tempMin;

    @Column(name = "temp_max", nullable = false)
    private double tempMax;

    @Column(name = "water_need", nullable = false, length = 10)
    private String waterNeed;

    @Column(name = "cost_per_acre", nullable = false)
    private double costPerAcre;

    @Column(name = "yield_q_per_acre", nullable = false)
    private double yieldQPerAcre;

    @Column(name = "price_per_q", nullable = false)
    private double pricePerQ;

    @Column(nullable = false, length = 10)
    private String demand;

    @Column(name = "price_volatility", nullable = false, length = 10)
    private String priceVolatility;

    @Column(name = "weather_sensitivity", nullable = false, length = 10)
    private String weatherSensitivity;

    @Column(name = "duration_days", nullable = false)
    private int durationDays;

    @Column(length = 255)
    private String source;

    @Column(name = "source_year", length = 50)
    private String sourceYear;

    @Column(name = "market_names", length = 255)
    private String marketNames;

    @Column(nullable = false)
    private boolean active = true;

    public CropProfile toProfile() {
        return new CropProfile(name, CropCsv.list(idealSoils), CropCsv.list(okSoils), CropCsv.list(seasons),
                tempMin, tempMax, waterNeed, costPerAcre, yieldQPerAcre, pricePerQ, demand,
                priceVolatility, weatherSensitivity, durationDays);
    }

    public static Crop fromCsvRow(CropCsv.Row row) {
        CropProfile p = row.profile();
        Crop c = new Crop();
        c.setName(p.name());
        c.setMarathiName(row.marathiName());
        c.setIdealSoils(String.join("|", p.idealSoils()));
        c.setOkSoils(String.join("|", p.okSoils()));
        c.setSeasons(String.join("|", p.seasons()));
        c.setTempMin(p.tempMin());
        c.setTempMax(p.tempMax());
        c.setWaterNeed(p.waterNeed());
        c.setCostPerAcre(p.costPerAcre());
        c.setYieldQPerAcre(p.yieldQPerAcre());
        c.setPricePerQ(p.pricePerQ());
        c.setDemand(p.demand());
        c.setPriceVolatility(p.priceVolatility());
        c.setWeatherSensitivity(p.weatherSensitivity());
        c.setDurationDays(p.durationDays());
        c.setSource(row.source());
        c.setSourceYear(row.sourceYear());
        c.setMarketNames(row.marketNames());
        c.setActive(true);
        return c;
    }
}
