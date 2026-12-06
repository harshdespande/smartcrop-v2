package com.smartcrop.scoring;

import java.util.List;

public record CropProfile(
        String name,
        List<String> idealSoils,
        List<String> okSoils,
        List<String> seasons,
        double tempMin,
        double tempMax,
        String waterNeed,
        double costPerAcre,
        double yieldQPerAcre,
        double pricePerQ,
        String demand,
        String priceVolatility,
        String weatherSensitivity,
        int durationDays) {

    public CropProfile withPrice(double newPricePerQ) {
        return new CropProfile(name, idealSoils, okSoils, seasons, tempMin, tempMax, waterNeed, costPerAcre,
                yieldQPerAcre, newPricePerQ, demand, priceVolatility, weatherSensitivity, durationDays);
    }
}
