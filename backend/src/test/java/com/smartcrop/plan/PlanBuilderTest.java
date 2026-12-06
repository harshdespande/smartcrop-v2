package com.smartcrop.plan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.smartcrop.scoring.CropCsv;
import com.smartcrop.scoring.CropProfile;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class PlanBuilderTest {

    private static final Map<String, CropProfile> CROPS = load();

    private static Map<String, CropProfile> load() {
        try (InputStream in = PlanBuilderTest.class.getResourceAsStream("/data/crops_seed.csv")) {
            return CropCsv.parse(in).stream().map(CropCsv.Row::profile)
                    .collect(Collectors.toMap(CropProfile::name, Function.identity()));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static final LocalDate NOV_1 = LocalDate.of(2026, 11, 1);

    @Test
    void stageCostsAddUpExactlyToTotalCost() {
        for (CropProfile c : CROPS.values()) {
            PlanBuilder.Plan p = PlanBuilder.build(c, 2.5, "well", NOV_1);
            long sum = p.stages().stream().mapToLong(PlanBuilder.Stage::cost).sum();
            assertEquals(p.totalCost(), sum, c.name());
            assertEquals(Math.round(c.costPerAcre() * 2.5), p.totalCost());
        }
    }

    @Test
    void sharesAddUpTo100() {
        assertEquals(100, PlanBuilder.SHARES.values().stream().mapToInt(Integer::intValue).sum());
    }

    @Test
    void handCheckedWheatPlan() {
        PlanBuilder.Plan p = PlanBuilder.build(CROPS.get("Wheat"), 1, "well", NOV_1);
        assertEquals(120, p.durationDays());
        assertEquals(LocalDate.of(2027, 3, 1), p.harvestDate());
        PlanBuilder.Stage prep = p.stages().get(0);
        assertEquals("prep", prep.key());
        assertEquals(-10, prep.startDay());
        assertEquals(LocalDate.of(2026, 10, 22), prep.startDate());
        assertEquals(3300, prep.cost());
        PlanBuilder.Stage water = p.stages().stream().filter(s -> s.key().equals("water")).findFirst().orElseThrow();
        assertTrue(water.note().startsWith("About 13 irrigations, one every 9 days"));
        assertNull(p.warning());
    }

    @Test
    void stagesAreInOrderAndHarvestIsLast() {
        for (CropProfile c : CROPS.values()) {
            List<PlanBuilder.Stage> s = PlanBuilder.build(c, 1, "well", NOV_1).stages();
            for (int i = 1; i < s.size(); i++) {
                assertTrue(s.get(i).startDay() >= s.get(i - 1).startDay(), c.name());
            }
            assertEquals("harvest", s.get(s.size() - 1).key());
            assertEquals(c.durationDays(), s.get(s.size() - 1).endDay());
        }
    }

    @Test
    void nurseryCropStartsBeforeSowingDay() {
        PlanBuilder.Plan tomato = PlanBuilder.build(CROPS.get("Tomato"), 1, "well", NOV_1);
        assertEquals(-21, tomato.stages().get(0).startDay());
        assertTrue(tomato.stages().stream().anyMatch(s -> s.title().contains("transplant") && s.startDay() == -14));
    }

    @Test
    void rainfedAndLegumeTextsChange() {
        PlanBuilder.Plan soy = PlanBuilder.build(CROPS.get("Soybean"), 1, "rainfed", LocalDate.of(2026, 6, 20));
        assertTrue(soy.stages().stream().anyMatch(s -> s.note().startsWith("No irrigation")));
        assertTrue(soy.stages().stream().anyMatch(s -> s.note().startsWith("Legumes fix their own nitrogen")));
    }

    @Test
    void outOfSeasonDateGivesWarning() {
        String w = PlanBuilder.build(CROPS.get("Wheat"), 1, "well", LocalDate.of(2026, 7, 10)).warning();
        assertTrue(w.contains("outside the usual sowing time for Wheat"));
        assertTrue(w.contains("Winter (Rabi) 1 Oct to 30 Nov"));
        assertNull(PlanBuilder.build(CROPS.get("Soybean"), 1, "well", LocalDate.of(2026, 7, 10)).warning());
    }

    @Test
    void defaultSowingDateIsTodayInsideWindowOrNextWindowStart() {
        assertEquals(LocalDate.of(2026, 11, 15), PlanBuilder.defaultSowingDate("winter", LocalDate.of(2026, 11, 15)));
        assertEquals(LocalDate.of(2027, 6, 1), PlanBuilder.defaultSowingDate("rainy", LocalDate.of(2026, 12, 6)));
        assertEquals(LocalDate.of(2027, 2, 1), PlanBuilder.defaultSowingDate("summer", LocalDate.of(2026, 12, 6)));
        assertEquals(LocalDate.of(2027, 10, 1), PlanBuilder.defaultSowingDate("winter", LocalDate.of(2026, 12, 6)));
    }
}
