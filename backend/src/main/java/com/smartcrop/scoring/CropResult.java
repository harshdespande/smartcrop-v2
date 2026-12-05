package com.smartcrop.scoring;

import java.util.List;
import java.util.Map;

public record CropResult(
        int rank,
        String name,
        int score,
        String rating,
        boolean feasible,
        List<Blocker> blockers,
        Double affordableAcres,
        List<Factor> factors,
        Map<String, Risk> risk,
        Economics economics,
        int durationDays,
        String summary) {

    public CropResult withRank(int newRank) {
        return new CropResult(newRank, name, score, rating, feasible, blockers, affordableAcres,
                factors, risk, economics, durationDays, summary);
    }

    public Factor factor(String key) {
        return factors.stream().filter(f -> f.key().equals(key)).findFirst().orElseThrow();
    }

    public record Factor(String key, String label, int weight, int score, double raw,
                         double points, String rating, String reason) {
    }

    public record Blocker(String key, String tag, String reason) {
    }

    public record Risk(String level, String reason) {
    }

    public record Economics(long cost, double yieldQuintals, double pricePerQuintal, long revenue,
                            long profit, long profitLow, long profitHigh, int priceSwingPct,
                            double returnPerRupee) {
    }
}
