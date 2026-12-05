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
}
