package com.smartcrop.scoring;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class CropCsv {

    public record Row(CropProfile profile, String marathiName, String source, String sourceYear, String marketNames) {
    }

    private CropCsv() {
    }

    public static List<Row> parse(InputStream in) throws IOException {
        List<Row> rows = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String headerLine = reader.readLine();
            if (headerLine == null) {
                return rows;
            }
            String[] header = headerLine.trim().split(",");
            String line;
            int lineNo = 1;
            while ((line = reader.readLine()) != null) {
                lineNo++;
                if (line.isBlank()) {
                    continue;
                }
                String[] cells = line.split(",", -1);
                if (cells.length != header.length) {
                    throw new IOException("Line " + lineNo + ": expected " + header.length
                            + " values but found " + cells.length);
                }
                Map<String, String> v = new HashMap<>();
                for (int i = 0; i < header.length; i++) {
                    v.put(header[i], cells[i].trim());
                }
                CropProfile profile = new CropProfile(
                        v.get("name"),
                        list(v.get("ideal_soils")),
                        list(v.get("ok_soils")),
                        list(v.get("seasons")),
                        Double.parseDouble(v.get("temp_min")),
                        Double.parseDouble(v.get("temp_max")),
                        v.get("water_need"),
                        Double.parseDouble(v.get("cost_per_acre")),
                        Double.parseDouble(v.get("yield_q_per_acre")),
                        Double.parseDouble(v.get("price_per_q")),
                        v.get("demand"),
                        v.get("price_volatility"),
                        v.get("weather_sensitivity"),
                        Integer.parseInt(v.get("duration_days")));
                rows.add(new Row(profile, v.get("marathi_name"), v.get("source"), v.get("source_year"),
                        v.get("market_names")));
            }
        }
        return rows;
    }

    public static List<String> list(String cell) {
        if (cell == null || cell.isBlank()) {
            return List.of();
        }
        return Arrays.stream(cell.split("\\|")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }
}
