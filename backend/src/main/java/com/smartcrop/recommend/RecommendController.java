package com.smartcrop.recommend;

import com.smartcrop.crop.Crop;
import com.smartcrop.crop.CropRepository;
import com.smartcrop.scoring.CropProfile;
import com.smartcrop.scoring.CropResult;
import com.smartcrop.scoring.FarmInput;
import com.smartcrop.scoring.ScoringEngine;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class RecommendController {

    static final String DISCLAIMER = "SmartCrop is a first-level decision aid. Crop costs, yields and prices "
            + "are indicative. It does not replace your Soil Health Card or advice from your local "
            + "agriculture officer.";

    private final CropRepository crops;

    public RecommendController(CropRepository crops) {
        this.crops = crops;
    }

    @PostMapping("/recommend")
    public RecommendResponse recommend(@Valid @RequestBody RecommendRequest req) {
        List<CropProfile> profiles = crops.findByActiveTrueOrderByNameAsc().stream()
                .map(Crop::toProfile)
                .toList();
        FarmInput farm = new FarmInput(req.soil(), req.areaAcres(), req.irrigation(), req.water(),
                req.budget(), req.season(), null);
        List<CropResult> results = ScoringEngine.recommend(farm, profiles);
        int feasible = (int) results.stream().filter(CropResult::feasible).count();
        double temp = ScoringEngine.SEASON_TYPICAL_TEMP.get(req.season());
        String weatherNote = "Weather uses the typical temperature for the "
                + ScoringEngine.seasonName(req.season()) + " season (about " + Math.round(temp)
                + "°C). Live weather will be added later.";
        return new RecommendResponse(results, results.size(), feasible, weatherNote, DISCLAIMER);
    }
}
