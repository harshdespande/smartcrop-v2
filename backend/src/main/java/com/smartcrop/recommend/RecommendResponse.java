package com.smartcrop.recommend;

import com.smartcrop.scoring.CropResult;
import java.util.List;

public record RecommendResponse(
        List<CropResult> results,
        int totalCrops,
        int feasibleCount,
        String weatherNote,
        String disclaimer) {
}
