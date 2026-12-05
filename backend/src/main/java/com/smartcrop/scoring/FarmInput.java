package com.smartcrop.scoring;

public record FarmInput(
        String soil,
        double areaAcres,
        String irrigation,
        String water,
        double budget,
        String season,
        Double temperature) {
}
