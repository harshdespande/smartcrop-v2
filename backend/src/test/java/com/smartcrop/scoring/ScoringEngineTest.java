package com.smartcrop.scoring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class ScoringEngineTest {

    private static final List<CropProfile> CROPS = loadCrops();
    private static final Map<String, CropProfile> BY_NAME = CROPS.stream()
            .collect(Collectors.toMap(CropProfile::name, Function.identity()));

    private static List<CropProfile> loadCrops() {
        try (InputStream in = ScoringEngineTest.class.getResourceAsStream("/data/crops_seed.csv")) {
            return CropCsv.parse(in).stream().map(CropCsv.Row::profile).toList();
        } catch (Exception e) {
            throw new IllegalStateException("Could not read crops_seed.csv", e);
        }
    }

    private static FarmInput farm() {
        return new FarmInput("black", 1, "well", "medium", 100000, "winter", null);
    }

    private static FarmInput farm(String soil, double acres, String irrigation, String water,
                                  double budget, String season, Double temperature) {
        return new FarmInput(soil, acres, irrigation, water, budget, season, temperature);
    }

    private static CropResult score(String crop, FarmInput farm) {
        return ScoringEngine.scoreCrop(BY_NAME.get(crop), farm);
    }

    @Test
    void handCheckedOnionOnBlackSoilScores90() {
        CropResult r = score("Onion", farm());
        assertEquals(25.0, r.factor("soil").points());
        assertEquals(20.0, r.factor("weather").points());
        assertEquals(15.0, r.factor("water").points());
        assertEquals(11.3, r.factor("market").points());
        assertEquals(9.1, r.factor("profit").points());
        assertEquals(10.0, r.factor("budget").points());
        assertEquals(90, r.score());
        assertEquals("green", r.rating());
        assertTrue(r.feasible());
    }

    @Test
    void handCheckedOnionEconomicsForOneAcre() {
        CropResult.Economics e = score("Onion", farm()).economics();
        assertEquals(45000, e.cost());
        assertEquals(150000, e.revenue());
        assertEquals(105000, e.profit());
        assertEquals(45000, e.profitLow());
        assertEquals(165000, e.profitHigh());
        assertEquals(40, e.priceSwingPct());
        assertEquals(2.33, e.returnPerRupee());
    }

    @Test
    void indianRupeeFormat() {
        assertEquals("₹500", ScoringEngine.rupees(500));
        assertEquals("₹45,000", ScoringEngine.rupees(45000));
        assertEquals("₹1,50,000", ScoringEngine.rupees(150000));
        assertEquals("₹12,34,56,789", ScoringEngine.rupees(123456789));
    }

    @Test
    void weightsAddUpTo100() {
        assertEquals(100, ScoringEngine.WEIGHTS.values().stream().mapToInt(Integer::intValue).sum());
    }

    @Test
    void seedDataHasFifteenCrops() {
        assertEquals(15, CROPS.size());
    }

    @Test
    void scoreIsSumOfFactorPoints() {
        CropResult r = score("Onion", farm());
        double sum = r.factors().stream().mapToDouble(CropResult.Factor::points).sum();
        assertEquals(Math.round(sum), r.score());
        assertTrue(r.score() >= 0 && r.score() <= 100);
        assertEquals(6, r.factors().size());
    }

    @Test
    void colourRatingThresholds() {
        assertEquals("green", ScoringEngine.rating(70));
        assertEquals("yellow", ScoringEngine.rating(69.9));
        assertEquals("yellow", ScoringEngine.rating(45));
        assertEquals("red", ScoringEngine.rating(44.9));
    }

    @Test
    void blockedCropIsAlwaysRatedRed() {
        CropResult soy = score("Soybean", farm());
        assertFalse(soy.feasible());
        assertEquals("red", soy.rating());
    }

    @Test
    void resultsAreSortedAndRanked() {
        List<CropResult> results = ScoringEngine.recommend(farm(), CROPS);
        for (int i = 0; i < results.size(); i++) {
            assertEquals(i + 1, results.get(i).rank());
            if (i > 0) {
                CropResult prev = results.get(i - 1);
                CropResult cur = results.get(i);
                boolean ordered = (prev.feasible() && !cur.feasible())
                        || (prev.feasible() == cur.feasible() && prev.score() >= cur.score());
                assertTrue(ordered, "Wrong order at rank " + (i + 1));
            }
        }
    }

    @Test
    void overBudgetCropNeverBeatsAnAffordableOne() {
        List<CropResult> results = ScoringEngine.recommend(
                farm("black", 2, "well", "medium", 60000, "winter", null), CROPS);
        assertTrue(results.get(0).feasible());
        assertTrue(results.get(0).economics().cost() <= 60000);
        CropResult onion = results.stream().filter(r -> r.name().equals("Onion")).findFirst().orElseThrow();
        assertFalse(onion.feasible());
        assertEquals("budget", onion.blockers().get(0).key());
        assertEquals(1.3, onion.affordableAcres());
    }

    @Test
    void feasibleCropsAlwaysRankedAboveBlockedOnes() {
        for (String soil : List.of("black", "sandy")) {
            for (String season : List.of("rainy", "summer")) {
                for (String water : List.of("low", "high")) {
                    for (double budget : List.of(20000.0, 150000.0)) {
                        List<CropResult> results = ScoringEngine.recommend(
                                farm(soil, 1, "well", water, budget, season, null), CROPS);
                        boolean seenBlocked = false;
                        for (CropResult r : results) {
                            if (!r.feasible()) {
                                seenBlocked = true;
                            }
                            assertFalse(seenBlocked && r.feasible(), "Feasible crop below a blocked one");
                        }
                    }
                }
            }
        }
    }

    @Test
    void outOfSeasonAndDryCropsAreBlocked() {
        CropResult soy = score("Soybean", farm());
        assertTrue(soy.blockers().stream().anyMatch(b -> b.key().equals("season")));
        CropResult cucumber = score("Cucumber", farm("black", 1, "well", "low", 100000, "summer", null));
        assertTrue(cucumber.blockers().stream().anyMatch(b -> b.key().equals("water")));
    }

    @Test
    void profitRangeBracketsExpectedProfit() {
        for (CropProfile c : CROPS) {
            CropResult.Economics e = ScoringEngine.scoreCrop(c, farm()).economics();
            assertTrue(e.profitLow() < e.profit() && e.profit() < e.profitHigh(), c.name());
        }
        assertTrue(score("Wheat", farm()).economics().priceSwingPct()
                < score("Tomato", farm()).economics().priceSwingPct());
    }

    @Test
    void outOfSeasonCropScoresLowerAndFlagsWeatherRisk() {
        CropResult winter = score("Soybean", farm());
        CropResult rainy = score("Soybean", farm("black", 1, "well", "medium", 100000, "rainy", null));
        assertTrue(rainy.score() > winter.score());
        assertEquals("high", winter.risk().get("weather").level());
    }

    @Test
    void rainfedOutsideMonsoonLosesWater() {
        assertEquals(1, ScoringEngine.effectiveWaterLevel("medium", "rainfed", "summer"));
        assertEquals(2, ScoringEngine.effectiveWaterLevel("medium", "rainfed", "rainy"));
        assertEquals(3, ScoringEngine.effectiveWaterLevel("medium", "drip", "summer"));
    }

    @Test
    void smallBudgetFlagsBudgetRisk() {
        CropResult r = score("Potato", farm("black", 1, "well", "medium", 20000, "winter", null));
        assertEquals("high", r.risk().get("budget").level());
        assertTrue(r.factor("budget").score() < 50);
    }

    @Test
    void economicsScaleWithArea() {
        CropResult.Economics one = score("Tomato", farm()).economics();
        CropResult.Economics two = score("Tomato", farm("black", 2, "well", "medium", 200000, "winter", null)).economics();
        assertEquals(2 * one.cost(), two.cost());
        assertEquals(2 * one.profit(), two.profit());
    }

    @Test
    void temperatureChangesWeatherScore() {
        CropResult warm = score("Okra", farm("black", 1, "well", "medium", 100000, "summer", 30.0));
        CropResult cold = score("Okra", farm("black", 1, "well", "medium", 100000, "summer", 12.0));
        assertTrue(warm.factor("weather").score() > cold.factor("weather").score());
    }

    @Test
    void everyFactorHasAReasonAndEveryCropHasFourRisks() {
        for (CropResult r : ScoringEngine.recommend(farm("sandy", 1, "well", "low", 100000, "winter", null), CROPS)) {
            assertTrue(r.factors().stream().allMatch(f -> f.reason() != null && !f.reason().isBlank()));
            assertEquals(Set.of("water", "weather", "market", "budget"), r.risk().keySet());
        }
    }

    @Test
    void everySoilReturnsEveryCrop() {
        for (String soil : ScoringEngine.SOILS) {
            assertEquals(CROPS.size(), ScoringEngine.recommend(
                    farm(soil, 1, "well", "medium", 100000, "winter", null), CROPS).size());
        }
    }

    private static CropResult.Economics econ(double roi) {
        return new CropResult.Economics(1000, 0, 0, 0, Math.round(roi * 1000), 0, 0, 0, roi);
    }

    @Test
    void profitScoreRisesSmoothlyAndNeverTiesAtTheTop() {
        List<Double> scores = new ArrayList<>();
        for (double roi : List.of(0.5, 1.0, 2.0, 3.0, 5.0, 7.0, 10.0)) {
            scores.add(ScoringEngine.profitScoreValue(econ(roi)));
        }
        for (int i = 1; i < scores.size(); i++) {
            assertTrue(scores.get(i) > scores.get(i - 1));
        }
        assertTrue(scores.stream().allMatch(s -> s > 0 && s < 100));
        assertEquals(70, Math.round(ScoringEngine.profitScoreValue(econ(3))));
        assertTrue(ScoringEngine.profitScoreValue(econ(5)) < ScoringEngine.profitScoreValue(econ(7)) - 5);
    }

    @Test
    void profitScoreIsZeroForALoss() {
        assertEquals(0.0, ScoringEngine.profitScoreValue(
                new CropResult.Economics(1000, 0, 0, 500, -500, 0, 0, 0, -0.5)));
    }
}
