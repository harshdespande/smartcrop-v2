package com.smartcrop.recommend;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RecommendRequest(
        @NotNull @Pattern(regexp = "black|red|loamy|sandy_loam|clay|sandy",
                message = "must be one of black, red, loamy, sandy_loam, clay, sandy") String soil,
        @NotNull @Pattern(regexp = "rainy|winter|summer",
                message = "must be one of rainy, winter, summer") String season,
        @NotNull @Pattern(regexp = "low|medium|high",
                message = "must be one of low, medium, high") String water,
        @NotNull @Pattern(regexp = "rainfed|well|canal|drip",
                message = "must be one of rainfed, well, canal, drip") String irrigation,
        @NotNull @DecimalMin("0.1") @DecimalMax("1000") Double areaAcres,
        @NotNull @DecimalMin("1000") @DecimalMax("100000000") Double budget,
        @Size(max = 60) String district,
        @Size(max = 100) String village) {
}
