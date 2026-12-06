package com.smartcrop.scoring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SensitivityTest {

    private static final List<CropProfile> CROPS = load();

    private static List<CropProfile> load() {
        try (InputStream in = SensitivityTest.class.getResourceAsStream("/data/crops_seed.csv")) {
            return CropCsv.parse(in).stream().map(CropCsv.Row::profile).toList();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static List<CropResult> rank(String soil, String season, String water, double budget) {
        return ScoringEngine.recommend(new FarmInput(soil, 1, "well", water, budget, season, null), CROPS);
    }

    @Test
    void shiftedWeightsAlwaysSumTo100AndStayPositive() {
        for (String key : ScoringEngine.WEIGHTS.keySet()) {
            for (double delta : new double[] {5, -5, 10, -10, 40, -40}) {
                Map<String, Double> w = Sensitivity.shiftedWeights(ScoringEngine.WEIGHTS, key, delta);
                assertEquals(100.0, w.values().stream().mapToDouble(Double::doubleValue).sum(), 1e-9);
                assertTrue(w.values().stream().allMatch(v -> v >= 0));
                assertNotEquals(ScoringEngine.WEIGHTS.get(key).doubleValue(), w.get(key));
            }
        }
    }

    @Test
    void handCheckedShiftOfSoilWeight() {
        Map<String, Double> w = Sensitivity.shiftedWeights(ScoringEngine.WEIGHTS, "soil", 10);
        assertEquals(35.0, w.get("soil"), 1e-9);
        assertEquals(20 - 10 * 20 / 75.0, w.get("weather"), 1e-9);
        assertEquals(10 - 10 * 10 / 75.0, w.get("budget"), 1e-9);
    }

    @Test
    void thereAreTwelveScenarios() {
        assertEquals(12, Sensitivity.scenarios().size());
    }

    @Test
    void baseWeightsReproduceTheNormalWinner() {
        Map<String, Double> base = new java.util.LinkedHashMap<>();
        ScoringEngine.WEIGHTS.forEach((k, v) -> base.put(k, v.doubleValue()));
        for (String soil : List.of("black", "sandy")) {
            for (String season : List.of("rainy", "winter", "summer")) {
                for (String water : List.of("low", "high")) {
                    List<CropResult> feasible = rank(soil, season, water, 100000).stream()
                            .filter(CropResult::feasible).toList();
                    if (!feasible.isEmpty()) {
                        assertEquals(feasible.get(0).name(), Sensitivity.winner(feasible, base).name());
                    }
                }
            }
        }
    }

    @Test
    void checkGivesConsistentResultsAcrossManyFarms() {
        Set<String> seen = new HashSet<>();
        for (String soil : ScoringEngine.SOILS) {
            for (String season : ScoringEngine.SEASONS) {
                for (String water : ScoringEngine.WATER_LEVELS) {
                    List<CropResult> ranked = rank(soil, season, water, 150000);
                    Sensitivity.Result r = Sensitivity.check(ranked);
                    if (r == null) {
                        continue;
                    }
                    seen.add(r.status());
                    assertEquals(ranked.get(0).name(), r.top());
                    assertTrue(r.message().contains(r.top()));
                    if (r.status().equals("close_call") || r.status().equals("mostly_stable")) {
                        assertTrue(r.kept() < r.total());
                        assertEquals(r.status().equals("mostly_stable"), r.kept() >= Sensitivity.MOSTLY_STABLE_FROM);
                        assertEquals(r.total() - r.kept(), r.challengers().stream().mapToInt(Sensitivity.Challenger::wins).sum());
                        assertNotEquals(r.top(), r.challengers().get(0).name());
                    }
                    if (r.status().equals("stable")) {
                        assertEquals(12, r.kept());
                    }
                }
            }
        }
        assertTrue(seen.contains("stable"));
        assertTrue(seen.contains("mostly_stable"));
    }

    @Test
    void noFeasibleCropGivesNull() {
        assertNull(Sensitivity.check(rank("black", "summer", "low", 1000)));
    }
}
