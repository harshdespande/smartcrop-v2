package com.smartcrop.scoring;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Sensitivity check: does the top crop stay on top when the weights change?
 *
 * Each of the six factor weights is moved up and then down by STEP points. The
 * difference is spread over the other five weights in proportion, so the total
 * stays 100. That gives 12 weight changes. The crops that pass every hard limit
 * are scored again with each set of weights, and we count how often the same crop wins.
 */
public final class Sensitivity {

    public static final int STEP = 10;

    /** Kept in at least this many of the 12 changes: mostly stable. Fewer: close call. */
    public static final int MOSTLY_STABLE_FROM = 9;

    public record Challenger(String name, int wins) {
    }

    public record Result(String status, String top, int kept, int total, int margin,
                         List<Challenger> challengers, String message) {
    }

    private Sensitivity() {
    }

    /** Weights with one factor moved by delta and the others adjusted so the total stays 100. */
    public static Map<String, Double> shiftedWeights(Map<String, Integer> base, String key, double delta) {
        double old = base.get(key);
        double now = Math.max(0, Math.min(100, old + delta));
        double change = now - old;
        double others = 100 - old;
        Map<String, Double> out = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> e : base.entrySet()) {
            if (e.getKey().equals(key)) {
                out.put(e.getKey(), now);
            } else {
                double share = others == 0 ? 0 : e.getValue() / others;
                out.put(e.getKey(), e.getValue() - change * share);
            }
        }
        return out;
    }

    /** The 12 weight sets: every factor up STEP and down STEP. */
    public static List<Map<String, Double>> scenarios() {
        List<Map<String, Double>> out = new ArrayList<>();
        for (String key : ScoringEngine.WEIGHTS.keySet()) {
            out.add(shiftedWeights(ScoringEngine.WEIGHTS, key, STEP));
            out.add(shiftedWeights(ScoringEngine.WEIGHTS, key, -STEP));
        }
        return out;
    }

    /** Score with the given weights, using each factor's unrounded score. */
    public static double rescore(CropResult crop, Map<String, Double> weights) {
        double total = 0;
        for (CropResult.Factor f : crop.factors()) {
            total += weights.get(f.key()) * f.raw() / 100;
        }
        return total;
    }

    /** The winner among the crops given (already in ranked order; earlier one wins a tie). */
    public static CropResult winner(List<CropResult> feasible, Map<String, Double> weights) {
        CropResult best = null;
        double bestScore = -1;
        for (CropResult c : feasible) {
            double s = rescore(c, weights);
            if (s > bestScore + 1e-9) {
                best = c;
                bestScore = s;
            }
        }
        return best;
    }

    /** Check a ranked result list. Returns null when no crop fits. */
    public static Result check(List<CropResult> ranked) {
        List<CropResult> feasible = ranked.stream().filter(CropResult::feasible).toList();
        if (feasible.isEmpty()) {
            return null;
        }
        CropResult top = feasible.get(0);
        if (feasible.size() == 1) {
            return new Result("single", top.name(), 0, 0, 0, List.of(),
                    "Only " + top.name() + " fits all your limits, so there is nothing to compare.");
        }
        List<Map<String, Double>> sets = scenarios();
        Map<String, Integer> wins = new LinkedHashMap<>();
        int kept = 0;
        for (Map<String, Double> w : sets) {
            CropResult win = winner(feasible, w);
            if (win.name().equals(top.name())) {
                kept++;
            } else {
                wins.merge(win.name(), 1, Integer::sum);
            }
        }
        int margin = top.score() - feasible.get(1).score();
        List<Challenger> challengers = wins.entrySet().stream()
                .sorted((a, b) -> b.getValue() - a.getValue())
                .map(e -> new Challenger(e.getKey(), e.getValue()))
                .toList();
        int total = sets.size();
        if (kept == total) {
            return new Result("stable", top.name(), kept, total, margin, List.of(),
                    top.name() + " stays the top crop in all " + total + " weight changes we tried (each factor "
                            + "moved " + STEP + " points up and down). The result is stable.");
        }
        String others = String.join(", ", challengers.stream()
                .map(c -> c.name() + " (" + c.wins() + ")").toList());
        if (kept >= MOSTLY_STABLE_FROM) {
            return new Result("mostly_stable", top.name(), kept, total, margin, challengers,
                    top.name() + " stays top in " + kept + " of " + total + " weight changes. In the others, "
                            + others + " would be top. The result is mostly stable.");
        }
        return new Result("close_call", top.name(), kept, total, margin, challengers,
                top.name() + " is top in only " + kept + " of " + total + " weight changes. In the others, "
                        + others + " would be top. It is a close call, so look at both.");
    }
}
