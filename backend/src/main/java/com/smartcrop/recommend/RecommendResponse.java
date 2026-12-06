package com.smartcrop.recommend;

import com.smartcrop.prices.PriceService.PriceQuote;
import com.smartcrop.scoring.CropResult;
import com.smartcrop.scoring.Sensitivity;
import java.util.List;
import java.util.Map;

public record RecommendResponse(
        List<CropResult> results,
        int totalCrops,
        int feasibleCount,
        String weatherNote,
        String priceNote,
        Map<String, PriceQuote> prices,
        String disclaimer,
        Sensitivity.Result sensitivity) {
}
