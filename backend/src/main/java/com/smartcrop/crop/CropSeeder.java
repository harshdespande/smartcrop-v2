package com.smartcrop.crop;

import com.smartcrop.scoring.CropCsv;
import java.io.InputStream;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
public class CropSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(CropSeeder.class);

    private final CropRepository crops;

    public CropSeeder(CropRepository crops) {
        this.crops = crops;
    }

    @Override
    public void run(String... args) throws Exception {
        List<CropCsv.Row> rows;
        try (InputStream in = new ClassPathResource("data/crops_seed.csv").getInputStream()) {
            rows = CropCsv.parse(in);
        }
        if (crops.count() == 0) {
            List<Crop> all = rows.stream().map(Crop::fromCsvRow).toList();
            crops.saveAll(all);
            log.info("Loaded {} crops from data/crops_seed.csv", all.size());
            return;
        }
        int filled = 0;
        for (CropCsv.Row row : rows) {
            Optional<Crop> existing = crops.findByNameIgnoreCase(row.profile().name());
            boolean missing = existing.isPresent() && existing.get().getMarketNames() == null;
            if (missing && row.marketNames() != null && !row.marketNames().isBlank()) {
                existing.get().setMarketNames(row.marketNames());
                crops.save(existing.get());
                filled++;
            }
        }
        if (filled > 0) {
            log.info("Added mandi names to {} crops", filled);
        }
    }
}
