package com.smartcrop.crop;

import com.smartcrop.scoring.CropCsv;
import java.io.InputStream;
import java.util.List;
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
        if (crops.count() > 0) {
            return;
        }
        try (InputStream in = new ClassPathResource("data/crops_seed.csv").getInputStream()) {
            List<Crop> rows = CropCsv.parse(in).stream().map(Crop::fromCsvRow).toList();
            crops.saveAll(rows);
            log.info("Loaded {} crops from data/crops_seed.csv", rows.size());
        }
    }
}
