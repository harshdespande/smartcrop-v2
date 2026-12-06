package com.smartcrop.admin;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public final class AdminDtos {

    public static final String SOIL = "black|red|loamy|sandy_loam|clay|sandy";
    public static final String SEASON = "rainy|winter|summer";
    public static final String LEVEL = "low|medium|high";

    private AdminDtos() {
    }

    public record Stats(long users, long farmers, long admins, long crops, long activeCrops, long cropsToVerify) {
    }

    public record UserView(Long id, String name, String email, String role, Instant createdAt) {
    }

    public record CropRequest(
            @NotBlank @Size(max = 100) String name,
            @Size(max = 100) String marathiName,
            @NotEmpty List<@Pattern(regexp = SOIL) String> idealSoils,
            @NotNull List<@Pattern(regexp = SOIL) String> okSoils,
            @NotEmpty List<@Pattern(regexp = SEASON) String> seasons,
            @NotNull @DecimalMin("-10") @DecimalMax("55") Double tempMin,
            @NotNull @DecimalMin("-10") @DecimalMax("55") Double tempMax,
            @NotNull @Pattern(regexp = LEVEL) String waterNeed,
            @NotNull @DecimalMin("1") @DecimalMax("10000000") Double costPerAcre,
            @NotNull @DecimalMin("0.1") @DecimalMax("10000") Double yieldQPerAcre,
            @NotNull @DecimalMin("1") @DecimalMax("1000000") Double pricePerQ,
            @NotNull @Pattern(regexp = LEVEL) String demand,
            @NotNull @Pattern(regexp = LEVEL) String priceVolatility,
            @NotNull @Pattern(regexp = LEVEL) String weatherSensitivity,
            @NotNull @Min(15) @Max(730) Integer durationDays,
            @Size(max = 255) String source,
            @Size(max = 50) String sourceYear,
            @Size(max = 255) String marketNames,
            @NotNull Boolean active) {
    }
}
