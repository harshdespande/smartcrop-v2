package com.smartcrop.prices;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

public final class PriceMath {

    private static final Pattern API_KEY = Pattern.compile("api-key=[^&\\s\"']+");

    private PriceMath() {
    }

    /** Middle value of the list (average of the two middle values for an even count). */
    public static double median(List<Double> values) {
        List<Double> sorted = new ArrayList<>();
        for (Double v : values) {
            if (v != null && v > 0) {
                sorted.add(v);
            }
        }
        if (sorted.isEmpty()) {
            throw new IllegalArgumentException("No prices");
        }
        Collections.sort(sorted);
        int n = sorted.size();
        return n % 2 == 1 ? sorted.get(n / 2) : (sorted.get(n / 2 - 1) + sorted.get(n / 2)) / 2.0;
    }

    /** Remove the API key from any text before it is logged or shown. */
    public static String hideKey(String text) {
        return text == null ? "" : API_KEY.matcher(text).replaceAll("api-key=***");
    }

    /** Split "A|B, C" into clean names: trimmed, no blanks, no duplicates. */
    public static List<String> names(String value) {
        List<String> out = new ArrayList<>();
        if (value == null) {
            return out;
        }
        for (String part : value.split("[|,]")) {
            String name = part.trim();
            if (!name.isEmpty() && out.stream().noneMatch(name::equalsIgnoreCase)) {
                out.add(name);
            }
        }
        return out;
    }
}
