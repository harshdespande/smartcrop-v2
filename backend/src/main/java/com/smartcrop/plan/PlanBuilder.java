package com.smartcrop.plan;

import com.smartcrop.scoring.CropProfile;
import com.smartcrop.scoring.ScoringEngine;
import java.time.LocalDate;
import java.time.MonthDay;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Cultivation plan: a stage-by-stage timeline for one crop, from land preparation
 * to harvest. Day 0 is sowing (or transplanting for nursery crops).
 *
 * All timings and cost shares are indicative. They come from the crop's duration and
 * general agronomy practice (SmartCrop v1 plan template), not from a local expert.
 */
public final class PlanBuilder {

    public static final Set<String> NURSERY_CROPS = Set.of("Tomato", "Brinjal", "Green Chilli", "Cabbage",
            "Cauliflower", "Onion");
    public static final Set<String> LEGUMES = Set.of("Soybean", "Groundnut");

    /** Days between irrigations for a crop with this water need. */
    public static final Map<String, Integer> IRRIGATION_GAP = Map.of("high", 5, "medium", 9, "low", 14);

    /** Share of the total crop cost spent in each stage (adds up to 100). */
    public static final Map<String, Integer> SHARES = new LinkedHashMap<>();

    /** Usual sowing windows used for the date check: [first day, last day]. */
    public static final Map<String, MonthDay[]> SOWING_WINDOWS = new LinkedHashMap<>();

    static {
        SHARES.put("prep", 15);
        SHARES.put("sow", 20);
        SHARES.put("weed", 10);
        SHARES.put("feed", 20);
        SHARES.put("water", 10);
        SHARES.put("protect", 10);
        SHARES.put("harvest", 15);
        SOWING_WINDOWS.put("rainy", new MonthDay[] {MonthDay.of(6, 1), MonthDay.of(7, 31)});
        SOWING_WINDOWS.put("winter", new MonthDay[] {MonthDay.of(10, 1), MonthDay.of(11, 30)});
        SOWING_WINDOWS.put("summer", new MonthDay[] {MonthDay.of(2, 1), MonthDay.of(3, 31)});
    }

    public static final String NOTE = "Timings and cost shares are indicative, based on the crop's duration and "
            + "general practice (SmartCrop plan template). Adjust them to your local conditions and follow your "
            + "Soil Health Card and local agriculture officer for fertiliser and spraying.";

    private static final DateTimeFormatter SHORT = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);

    public record Stage(String key, String title, String note, int startDay, int endDay,
                        LocalDate startDate, LocalDate endDate, long cost, int sharePct) {
    }

    public record Plan(String crop, double areaAcres, long totalCost, LocalDate sowingDate, LocalDate harvestDate,
                       int durationDays, String warning, List<Stage> stages, String note) {
    }

    private PlanBuilder() {
    }

    public static Plan build(CropProfile crop, double areaAcres, String irrigation, LocalDate sowingDate) {
        int days = crop.durationDays();
        long totalCost = Math.round(crop.costPerAcre() * areaAcres);
        boolean nursery = NURSERY_CROPS.contains(crop.name());
        boolean legume = LEGUMES.contains(crop.name());
        boolean rainfed = "rainfed".equals(irrigation);
        int gap = IRRIGATION_GAP.getOrDefault(crop.waterNeed(), 9);
        int rounds = Math.max(1, days / gap);

        List<String[]> rows = new ArrayList<>();
        rows.add(new String[] {"prep", String.valueOf(nursery ? -21 : -10), "0", "Prepare the land",
            "Plough, level and add farmyard manure. Make beds or ridges."});
        rows.add(nursery
                ? new String[] {"sow", "-14", "3", "Raise seedlings and transplant",
                    "Sow in a nursery bed first and transplant when seedlings are about 4 weeks old."}
                : new String[] {"sow", "0", "3", "Sow seed",
                    "Use good seed and keep the spacing recommended for the crop."});
        rows.add(new String[] {"weed", d(days, 0.05), d(days, 0.3), "Weeding and early care",
            "Remove weeds early, when the crop is small. Fill gaps."});
        rows.add(legume
                ? new String[] {"feed", d(days, 0.2), d(days, 0.55), "Feed the crop",
                    "Legumes fix their own nitrogen, so add phosphorus and sulphur mainly. Follow a soil test if you have one."}
                : new String[] {"feed", d(days, 0.2), d(days, 0.55), "Feed the crop",
                    "Apply fertiliser in two parts, at the early and middle stage. Follow a soil test if you have one."});
        rows.add(rainfed
                ? new String[] {"water", "0", String.valueOf(days - Math.round(days * 0.1f)), "Water",
                    "No irrigation: depend on rain. Plan sowing so the crop gets rain at flowering."}
                : new String[] {"water", "0", String.valueOf(days - Math.round(days * 0.1f)), "Irrigate",
                    "About " + rounds + " irrigations, one every " + gap + " days. Skip a round if it has rained."});
        rows.add(new String[] {"protect", d(days, 0.3), d(days, 0.85), "Watch for pests and disease",
            "Check leaves twice a week. Spray only when pests cross the damage limit."});
        rows.add(new String[] {"harvest", d(days, 0.85), String.valueOf(days), "Harvest",
            "Harvest at the right maturity and take the produce to the mandi quickly."});

        List<Stage> stages = new ArrayList<>();
        long assigned = 0;
        for (int i = 0; i < rows.size(); i++) {
            String[] r = rows.get(i);
            int share = SHARES.get(r[0]);
            long cost = i == rows.size() - 1 ? totalCost - assigned : Math.round(totalCost * share / 100.0);
            assigned += cost;
            int start = Integer.parseInt(r[1]);
            int end = Integer.parseInt(r[2]);
            stages.add(new Stage(r[0], r[3], r[4], start, end, sowingDate.plusDays(start), sowingDate.plusDays(end),
                    cost, share));
        }
        stages.sort(Comparator.comparingInt(Stage::startDay).thenComparingInt(Stage::endDay));

        return new Plan(crop.name(), areaAcres, totalCost, sowingDate, sowingDate.plusDays(days), days,
                seasonWarning(crop, sowingDate), List.copyOf(stages), NOTE);
    }

    /** The season whose usual sowing window contains this date, or null. */
    public static String windowSeason(LocalDate date) {
        MonthDay md = MonthDay.from(date);
        for (Map.Entry<String, MonthDay[]> w : SOWING_WINDOWS.entrySet()) {
            if (!md.isBefore(w.getValue()[0]) && !md.isAfter(w.getValue()[1])) {
                return w.getKey();
            }
        }
        return null;
    }

    /** A warning if the date is outside the crop's usual sowing windows, otherwise null. */
    public static String seasonWarning(CropProfile crop, LocalDate sowingDate) {
        String season = windowSeason(sowingDate);
        if (season != null && crop.seasons().contains(season)) {
            return null;
        }
        String windows = crop.seasons().stream()
                .filter(SOWING_WINDOWS::containsKey)
                .map(s -> capitalize(ScoringEngine.seasonName(s)) + " " + SOWING_WINDOWS.get(s)[0].format(SHORT) + " to "
                        + SOWING_WINDOWS.get(s)[1].format(SHORT))
                .collect(Collectors.joining("; "));
        return "Your sowing date (" + sowingDate.format(SHORT) + ") is outside the usual sowing time for "
                + crop.name() + ": " + windows + ". The crop may face the wrong weather.";
    }

    /** Today if it is inside the season's window, otherwise the next start of that window. */
    public static LocalDate defaultSowingDate(String season, LocalDate today) {
        MonthDay[] w = SOWING_WINDOWS.get(season);
        if (w == null) {
            return today;
        }
        MonthDay md = MonthDay.from(today);
        if (!md.isBefore(w[0]) && !md.isAfter(w[1])) {
            return today;
        }
        LocalDate start = w[0].atYear(today.getYear());
        return start.isBefore(today) ? start.plusYears(1) : start;
    }

    private static String capitalize(String text) {
        return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    private static String d(int days, double fraction) {
        return String.valueOf(Math.round(days * fraction));
    }
}
