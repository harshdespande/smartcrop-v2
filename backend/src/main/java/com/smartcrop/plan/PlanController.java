package com.smartcrop.plan;

import com.smartcrop.crop.Crop;
import com.smartcrop.crop.CropRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/plan")
public class PlanController {

    public record PlanRequest(
            @NotBlank @Size(max = 100) String crop,
            @NotNull @DecimalMin("0.1") @DecimalMax("1000") Double areaAcres,
            @NotNull @Pattern(regexp = "rainfed|well|canal|drip") String irrigation,
            @Pattern(regexp = "rainy|winter|summer") String season,
            LocalDate sowingDate) {
    }

    private final CropRepository crops;

    public PlanController(CropRepository crops) {
        this.crops = crops;
    }

    @PostMapping
    public PlanBuilder.Plan plan(@Valid @RequestBody PlanRequest req) {
        Crop crop = crops.findByNameIgnoreCase(req.crop().trim())
                .filter(Crop::isActive)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Crop not found"));
        LocalDate date = req.sowingDate();
        if (date == null) {
            String season = req.season() != null ? req.season() : crop.toProfile().seasons().get(0);
            date = PlanBuilder.defaultSowingDate(season, LocalDate.now(ZoneId.of("Asia/Kolkata")));
        }
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        if (date.isBefore(today.minusYears(1)) || date.isAfter(today.plusYears(2))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please choose a sowing date within the next two years");
        }
        return PlanBuilder.build(crop.toProfile(), req.areaAcres(), req.irrigation(), date);
    }
}
