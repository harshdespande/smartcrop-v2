package com.smartcrop.recommend;

import com.smartcrop.crop.Crop;
import com.smartcrop.crop.CropRepository;
import com.smartcrop.prices.PriceService;
import com.smartcrop.prices.PriceService.PriceQuote;
import com.smartcrop.scoring.CropProfile;
import com.smartcrop.scoring.CropResult;
import com.smartcrop.scoring.FarmInput;
import com.smartcrop.scoring.ScoringEngine;
import com.smartcrop.scoring.Sensitivity;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class RecommendService {

    static final String DISCLAIMER = "SmartCrop is a first-level decision aid. Crop costs and yields are "
            + "indicative and mandi prices change every day. It does not replace your Soil Health Card or advice "
            + "from your local agriculture officer.";

    static final String PRICE_NOTE = "Prices are the median mandi modal price from data.gov.in (Agmarknet), "
            + "refreshed daily. If your district has no recent price, the Maharashtra or India median is used; "
            + "if none is found, an indicative price.";

    private final CropRepository crops;
    private final PriceService priceService;

    public RecommendService(CropRepository crops, PriceService priceService) {
        this.crops = crops;
        this.priceService = priceService;
    }

    public RecommendResponse recommend(RecommendRequest req) {
        List<Crop> active = crops.findByActiveTrueOrderByNameAsc();
        Map<String, PriceQuote> prices = priceService.quotes(active, req.district());
        List<CropProfile> profiles = active.stream()
                .map(c -> c.toProfile().withPrice(prices.get(c.getName()).pricePerQ()))
                .toList();
        FarmInput farm = new FarmInput(req.soil(), req.areaAcres(), req.irrigation(), req.water(),
                req.budget(), req.season(), null);
        List<CropResult> results = ScoringEngine.recommend(farm, profiles);
        int feasible = (int) results.stream().filter(CropResult::feasible).count();
        double temp = ScoringEngine.SEASON_TYPICAL_TEMP.get(req.season());
        String weatherNote = "Weather uses the typical temperature for the "
                + ScoringEngine.seasonName(req.season()) + " season (about " + Math.round(temp)
                + "°C). Live weather will be added later.";
        return new RecommendResponse(results, results.size(), feasible, weatherNote, PRICE_NOTE, prices, DISCLAIMER,
                Sensitivity.check(results));
    }
}
