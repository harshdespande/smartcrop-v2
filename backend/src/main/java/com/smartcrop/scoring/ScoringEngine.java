package com.smartcrop.scoring;

import com.smartcrop.scoring.CropResult.Blocker;
import com.smartcrop.scoring.CropResult.Economics;
import com.smartcrop.scoring.CropResult.Factor;
import com.smartcrop.scoring.CropResult.Risk;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * SmartCrop weighted scoring engine.
 *
 * Pure Java: no database, no network, no AI. The same input always gives the
 * same ranking, so every number can be checked by hand and by unit tests.
 *
 * Each crop gets a 0-100 score on six factors. The final suitability score is
 * the weighted sum of the factor scores. Hard limits (budget, season, water)
 * are checked separately: a crop that fails one is still shown, but always
 * ranked below every crop that passes.
 */
public final class ScoringEngine {

    public static final Map<String, Integer> WEIGHTS = new LinkedHashMap<>();
    public static final Map<String, String> FACTOR_LABELS = new LinkedHashMap<>();

    static {
        WEIGHTS.put("soil", 25);
        WEIGHTS.put("weather", 20);
        WEIGHTS.put("water", 15);
        WEIGHTS.put("market", 15);
        WEIGHTS.put("profit", 15);
        WEIGHTS.put("budget", 10);
        FACTOR_LABELS.put("soil", "Soil");
        FACTOR_LABELS.put("weather", "Weather");
        FACTOR_LABELS.put("water", "Water");
        FACTOR_LABELS.put("market", "Market");
        FACTOR_LABELS.put("profit", "Profit");
        FACTOR_LABELS.put("budget", "Budget");
    }

    public static final List<String> SOILS = List.of("black", "red", "loamy", "sandy_loam", "clay", "sandy");
    public static final List<String> SEASONS = List.of("rainy", "winter", "summer");
    public static final List<String> WATER_LEVELS = List.of("low", "medium", "high");
    public static final List<String> IRRIGATION = List.of("rainfed", "well", "canal", "drip");

    /** Typical average temperature (deg C) used when live weather is not available. */
    public static final Map<String, Double> SEASON_TYPICAL_TEMP = Map.of(
            "rainy", 27.0, "winter", 20.0, "summer", 33.0);

    /** How far the market price can move at harvest, by price volatility. */
    public static final Map<String, Double> PRICE_SWING = Map.of(
            "low", 0.10, "medium", 0.25, "high", 0.40);

    /** Return per rupee at which the profit score reaches about 63. */
    public static final double PROFIT_CURVE = 2.5;

    /** Colour rating thresholds: green from 70, yellow from 45, red below 45. */
    public static final int GREEN_FROM = 70;
    public static final int YELLOW_FROM = 45;

    private static final Map<String, Integer> LEVEL = Map.of("low", 1, "medium", 2, "high", 3);
    private static final Map<Integer, String> LEVEL_NAME = Map.of(1, "low", 2, "medium", 3, "high");

    private ScoringEngine() {
    }

    public static String soilName(String soil) {
        return switch (soil) {
            case "black" -> "Black";
            case "red" -> "Red";
            case "loamy" -> "Loamy";
            case "sandy_loam" -> "Sandy loam";
            case "clay" -> "Clay";
            case "sandy" -> "Sandy";
            default -> soil;
        };
    }

    public static String seasonName(String season) {
        return switch (season) {
            case "rainy" -> "rainy (Kharif)";
            case "winter" -> "winter (Rabi)";
            case "summer" -> "summer (Zaid)";
            default -> season;
        };
    }

    public static String rating(double score) {
        if (score >= GREEN_FROM) {
            return "green";
        }
        if (score >= YELLOW_FROM) {
            return "yellow";
        }
        return "red";
    }

    record Scored(double score, String reason) {
    }

    static Scored soilScore(CropProfile crop, String soil) {
        String s = soilName(soil);
        if (crop.idealSoils().contains(soil)) {
            return new Scored(100, s + " soil is ideal for " + crop.name() + ".");
        }
        if (crop.okSoils().contains(soil)) {
            return new Scored(60, s + " soil is suitable for " + crop.name() + ", but not ideal.");
        }
        return new Scored(20, s + " soil is poorly suited to " + crop.name() + ".");
    }

    static Scored weatherScore(CropProfile crop, String season, double temperature) {
        boolean inSeason = crop.seasons().contains(season);
        double seasonFit = inSeason ? 100 : 20;

        double gap = 0;
        double tempFit = 100;
        if (temperature < crop.tempMin()) {
            gap = crop.tempMin() - temperature;
        } else if (temperature > crop.tempMax()) {
            gap = temperature - crop.tempMax();
        }
        if (gap > 0) {
            tempFit = clamp(100 - gap * 12);
        }
        double score = 0.6 * seasonFit + 0.4 * tempFit;

        String temp = String.format(Locale.ROOT, "%.0f", temperature);
        String reason;
        if (!inSeason) {
            reason = crop.name() + " is not normally grown in the " + seasonName(season) + " season.";
        } else if (gap > 0) {
            reason = "Expected temperature " + temp + "°C is outside the crop's range of "
                    + num(crop.tempMin()) + "-" + num(crop.tempMax()) + "°C.";
        } else {
            reason = "Expected temperature " + temp + "°C suits the crop.";
        }
        return new Scored(score, reason);
    }

    /**
     * How much water the farmer can realistically supply (1 = low, 3 = high).
     * Rainfed farms outside the rainy season lose one level.
     * Drip irrigation stretches the same water further and gains one level.
     */
    public static int effectiveWaterLevel(String water, String irrigation, String season) {
        int level = LEVEL.get(water);
        if ("rainfed".equals(irrigation) && !"rainy".equals(season)) {
            level -= 1;
        }
        if ("drip".equals(irrigation)) {
            level += 1;
        }
        return Math.max(1, Math.min(3, level));
    }

    static Scored waterScore(CropProfile crop, int availableLevel) {
        int need = LEVEL.get(crop.waterNeed());
        int gap = need - availableLevel;
        if (gap <= 0) {
            return new Scored(100, "Your water supply covers the crop's " + crop.waterNeed() + " water need.");
        }
        if (gap == 1) {
            return new Scored(45, "The crop needs " + crop.waterNeed() + " water, but you have "
                    + LEVEL_NAME.get(availableLevel) + ".");
        }
        return new Scored(10, "The crop needs " + crop.waterNeed() + " water, much more than you have.");
    }

    /** Demand, reduced when prices are unstable. */
    static Scored marketScore(CropProfile crop) {
        int demand = switch (crop.demand()) {
            case "high" -> 100;
            case "medium" -> 70;
            default -> 40;
        };
        int penalty = switch (crop.priceVolatility()) {
            case "low" -> 0;
            case "medium" -> 10;
            default -> 25;
        };
        String stability = switch (crop.priceVolatility()) {
            case "low" -> "stable";
            case "medium" -> "somewhat unstable";
            default -> "very unstable";
        };
        return new Scored(demand - penalty, "Demand is " + crop.demand() + " and prices are " + stability + ".");
    }

    public static Economics economics(CropProfile crop, double areaAcres) {
        double cost = crop.costPerAcre() * areaAcres;
        double yieldQ = crop.yieldQPerAcre() * areaAcres;
        double revenue = yieldQ * crop.pricePerQ();
        double profit = revenue - cost;
        double roi = cost > 0 ? profit / cost : 0;
        double swing = PRICE_SWING.getOrDefault(crop.priceVolatility(), 0.25);
        return new Economics(
                Math.round(cost),
                round1(yieldQ),
                crop.pricePerQ(),
                Math.round(revenue),
                Math.round(profit),
                Math.round(revenue * (1 - swing) - cost),
                Math.round(revenue * (1 + swing) - cost),
                (int) Math.round(swing * 100),
                Math.round(roi * 100) / 100.0);
    }

    /**
     * Smooth curve instead of a hard cap: Rs 1 profit per Rs 1 spent scores 33,
     * Rs 3 scores 70, Rs 5 scores 86, Rs 7 scores 94. A loss scores 0.
     */
    public static double profitScoreValue(Economics econ) {
        if (econ.profit() <= 0) {
            return 0;
        }
        return clamp(100 * (1 - Math.exp(-econ.returnPerRupee() / PROFIT_CURVE)));
    }

    static Scored profitScore(Economics econ) {
        double score = profitScoreValue(econ);
        if (econ.profit() <= 0) {
            return new Scored(score, "Expected loss of " + rupees(-econ.profit()) + ".");
        }
        return new Scored(score, "Expected profit " + rupees(econ.profit()) + " on a cost of "
                + rupees(econ.cost()) + ".");
    }

    static Scored budgetScore(double cost, double budget) {
        if (budget >= cost) {
            return new Scored(100, "Total cost " + rupees(cost) + " fits your budget.");
        }
        double score = clamp(budget / cost * 100);
        return new Scored(score, "Total cost " + rupees(cost) + " is " + rupees(cost - budget)
                + " over your budget.");
    }

    record Feasibility(boolean feasible, List<Blocker> blockers, Double affordableAcres) {
    }

    static Feasibility feasibility(CropProfile crop, FarmInput farm, int waterLevel, double cost) {
        List<Blocker> blockers = new ArrayList<>();
        Double affordableAcres = null;

        if (cost > farm.budget()) {
            affordableAcres = Math.floor(farm.budget() / crop.costPerAcre() * 10) / 10;
            String reason = "Costs " + rupees(cost) + ", but your budget is " + rupees(farm.budget()) + ".";
            if (affordableAcres >= 0.2) {
                reason += " You can afford about " + num(affordableAcres) + " acres.";
            }
            blockers.add(new Blocker("budget", "Over budget", reason));
        }
        if (!crop.seasons().contains(farm.season())) {
            blockers.add(new Blocker("season", "Wrong season",
                    "Not grown in the " + seasonName(farm.season()) + " season."));
        }
        if (LEVEL.get(crop.waterNeed()) - waterLevel >= 2) {
            blockers.add(new Blocker("water", "Not enough water",
                    "Needs " + crop.waterNeed() + " water; your supply is far too low."));
        }
        return new Feasibility(blockers.isEmpty(), List.copyOf(blockers), affordableAcres);
    }

    static Map<String, Risk> riskProfile(CropProfile crop, FarmInput farm, double temperature,
                                         double waterScore, double cost) {
        Map<String, Risk> risk = new LinkedHashMap<>();

        if (waterScore >= 90) {
            risk.put("water", new Risk("low", "Your water supply is enough."));
        } else if (waterScore >= 45) {
            risk.put("water", new Risk("medium", "Water may run short in dry spells."));
        } else {
            risk.put("water", new Risk("high", "Water supply is far below what the crop needs."));
        }

        if (!crop.seasons().contains(farm.season())) {
            risk.put("weather", new Risk("high", "Grown out of season, so weather risk is high."));
        } else {
            int level = LEVEL.get(crop.weatherSensitivity());
            boolean offTemp = temperature < crop.tempMin() || temperature > crop.tempMax();
            if (offTemp) {
                level = Math.min(3, level + 1);
                risk.put("weather", new Risk(LEVEL_NAME.get(level),
                        "Temperature is outside the crop's comfortable range."));
            } else {
                String sens = crop.weatherSensitivity();
                risk.put("weather", new Risk(LEVEL_NAME.get(level),
                        Character.toUpperCase(sens.charAt(0)) + sens.substring(1) + " sensitivity to weather."));
            }
        }

        String vol = crop.priceVolatility();
        String marketReason = switch (vol) {
            case "low" -> "Prices are usually stable.";
            case "medium" -> "Prices can change at harvest.";
            default -> "Prices can swing a lot at harvest.";
        };
        risk.put("market", new Risk(vol, marketReason));

        double ratio = farm.budget() > 0 ? cost / farm.budget() : 99;
        if (ratio <= 0.8) {
            risk.put("budget", new Risk("low", "Cost is well within your budget."));
        } else if (ratio <= 1.0) {
            risk.put("budget", new Risk("medium", "Cost uses most of your budget."));
        } else {
            risk.put("budget", new Risk("high", "Cost is more than your budget."));
        }
        return risk;
    }

    public static CropResult scoreCrop(CropProfile crop, FarmInput farm) {
        double temperature = farm.temperature() != null
                ? farm.temperature()
                : SEASON_TYPICAL_TEMP.get(farm.season());
        Economics econ = economics(crop, farm.areaAcres());
        int waterLevel = effectiveWaterLevel(farm.water(), farm.irrigation(), farm.season());

        Map<String, Scored> raw = new LinkedHashMap<>();
        raw.put("soil", soilScore(crop, farm.soil()));
        raw.put("weather", weatherScore(crop, farm.season(), temperature));
        raw.put("water", waterScore(crop, waterLevel));
        raw.put("market", marketScore(crop));
        raw.put("profit", profitScore(econ));
        raw.put("budget", budgetScore(econ.cost(), farm.budget()));

        List<Factor> factors = new ArrayList<>();
        double total = 0;
        for (Map.Entry<String, Scored> e : raw.entrySet()) {
            String key = e.getKey();
            double score = e.getValue().score();
            double points = WEIGHTS.get(key) * score / 100;
            total += points;
            factors.add(new Factor(key, FACTOR_LABELS.get(key), WEIGHTS.get(key), (int) Math.round(score),
                    Math.round(score * 1_000_000) / 1_000_000.0, round1(points), rating(score),
                    e.getValue().reason()));
        }

        Map<String, Risk> risk = riskProfile(crop, farm, temperature, raw.get("water").score(), econ.cost());
        Feasibility feas = feasibility(crop, farm, waterLevel, econ.cost());
        int score = (int) Math.round(total);
        String rating = feas.feasible() ? rating(score) : "red";

        return new CropResult(0, crop.name(), score, rating, feas.feasible(), feas.blockers(),
                feas.affordableAcres(), List.copyOf(factors), risk, econ, crop.durationDays(),
                summary(crop.name(), score, factors));
    }

    /**
     * Score every crop and return them best-first with a rank. Crops that pass
     * every hard limit come first (by score, then profit); crops that fail one
     * come after, also by score, so the farmer can still see why.
     */
    public static List<CropResult> recommend(FarmInput farm, List<CropProfile> crops) {
        List<CropResult> scored = new ArrayList<>(crops.stream().map(c -> scoreCrop(c, farm)).toList());
        scored.sort(Comparator.comparing(CropResult::feasible)
                .thenComparingInt(CropResult::score)
                .thenComparingLong(r -> r.economics().profit())
                .reversed());
        List<CropResult> ranked = new ArrayList<>();
        for (int i = 0; i < scored.size(); i++) {
            ranked.add(scored.get(i).withRank(i + 1));
        }
        return ranked;
    }

    static String summary(String name, int score, List<Factor> factors) {
        List<String> strong = factors.stream().filter(f -> f.score() >= 80)
                .map(f -> f.label().toLowerCase(Locale.ROOT)).limit(3).toList();
        List<String> weak = factors.stream().filter(f -> f.score() < 50)
                .map(f -> f.label().toLowerCase(Locale.ROOT)).limit(2).toList();
        StringBuilder sb = new StringBuilder(name + " scores " + score + " out of 100.");
        if (!strong.isEmpty()) {
            sb.append(" Strong on ").append(join(strong)).append('.');
        }
        if (!weak.isEmpty()) {
            sb.append(" Weak on ").append(join(weak)).append('.');
        }
        return sb.toString();
    }

    static String join(List<String> items) {
        if (items.size() <= 1) {
            return String.join("", items);
        }
        return String.join(", ", items.subList(0, items.size() - 1)) + " and " + items.get(items.size() - 1);
    }

    /** Format a number the Indian way: Rs 1,50,000. */
    public static String rupees(double amount) {
        long value = Math.round(amount);
        String sign = value < 0 ? "-" : "";
        String s = Long.toString(Math.abs(value));
        if (s.length() <= 3) {
            return sign + "₹" + s;
        }
        String last3 = s.substring(s.length() - 3);
        String rest = s.substring(0, s.length() - 3);
        List<String> groups = new ArrayList<>();
        while (rest.length() > 2) {
            groups.add(0, rest.substring(rest.length() - 2));
            rest = rest.substring(0, rest.length() - 2);
        }
        if (!rest.isEmpty()) {
            groups.add(0, rest);
        }
        return sign + "₹" + String.join(",", groups) + "," + last3;
    }

    static String num(double value) {
        if (value == Math.rint(value)) {
            return Long.toString((long) value);
        }
        return Double.toString(value);
    }

    static double clamp(double value) {
        return Math.max(0, Math.min(100, value));
    }

    static double round1(double value) {
        return Math.round(value * 10) / 10.0;
    }
}
