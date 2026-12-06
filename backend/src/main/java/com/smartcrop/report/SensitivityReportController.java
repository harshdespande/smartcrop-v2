package com.smartcrop.report;

import com.smartcrop.recommend.RecommendRequest;
import com.smartcrop.recommend.RecommendResponse;
import com.smartcrop.recommend.RecommendService;
import com.smartcrop.scoring.ScoringEngine;
import com.smartcrop.scoring.Sensitivity;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Runs the sensitivity check for every combination of soil, season and water
 * (6 x 3 x 3 = 54 farm types) with one fixed area, budget and irrigation, using
 * today's prices. Used for the Validation chapter of the report.
 */
@RestController
@RequestMapping("/api/admin/reports")
public class SensitivityReportController {

    public record Row(String soil, String season, String water, String status, String top, int kept, int total,
                      int margin, String challengers) {
    }

    public record Report(double areaAcres, double budget, String irrigation, int step, int farms,
                         Map<String, Integer> counts, List<Row> rows) {
    }

    private final RecommendService recommend;

    public SensitivityReportController(RecommendService recommend) {
        this.recommend = recommend;
    }

    @GetMapping("/sensitivity")
    public Report sensitivity(@RequestParam(defaultValue = "1") double areaAcres,
                              @RequestParam(defaultValue = "150000") double budget,
                              @RequestParam(defaultValue = "well") String irrigation) {
        double area = Math.max(0.1, Math.min(1000, areaAcres));
        double money = Math.max(1000, Math.min(100000000, budget));
        String irr = ScoringEngine.IRRIGATION.contains(irrigation) ? irrigation : "well";
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String s : List.of("stable", "mostly_stable", "close_call", "single", "none")) {
            counts.put(s, 0);
        }
        List<Row> rows = new ArrayList<>();
        for (String soil : ScoringEngine.SOILS) {
            for (String season : ScoringEngine.SEASONS) {
                for (String water : ScoringEngine.WATER_LEVELS) {
                    RecommendResponse res = recommend.recommend(
                            new RecommendRequest(soil, season, water, irr, area, money, null, null));
                    Sensitivity.Result r = res.sensitivity();
                    String status = r == null ? "none" : r.status();
                    counts.merge(status, 1, Integer::sum);
                    rows.add(r == null
                            ? new Row(soil, season, water, status, "", 0, 0, 0, "")
                            : new Row(soil, season, water, status, r.top(), r.kept(), r.total(), r.margin(),
                                    r.challengers().stream().map(c -> c.name() + " (" + c.wins() + ")")
                                            .collect(Collectors.joining(", "))));
                }
            }
        }
        return new Report(area, money, irr, Sensitivity.STEP, rows.size(), counts, rows);
    }
}
