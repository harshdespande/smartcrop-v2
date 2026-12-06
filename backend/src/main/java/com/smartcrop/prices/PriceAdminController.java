package com.smartcrop.prices;

import com.smartcrop.crop.Crop;
import com.smartcrop.crop.CropRepository;
import com.smartcrop.prices.PriceService.PriceQuote;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/prices")
public class PriceAdminController {

    public record Status(boolean configured, boolean running, long rows, LocalDate latestDate,
                         List<PriceFetchLog> recentRuns) {
    }

    public record CropPrice(String crop, String marketNames, boolean active, double indicativePrice,
                            PriceQuote quote) {
    }

    private final PriceFetchService fetcher;
    private final PriceService priceService;
    private final MarketPriceRepository prices;
    private final PriceFetchLogRepository logs;
    private final CropRepository crops;

    public PriceAdminController(PriceFetchService fetcher, PriceService priceService, MarketPriceRepository prices,
                                PriceFetchLogRepository logs, CropRepository crops) {
        this.fetcher = fetcher;
        this.priceService = priceService;
        this.prices = prices;
        this.logs = logs;
        this.crops = crops;
    }

    @GetMapping("/status")
    public Status status() {
        LocalDate latest = prices.findTopByOrderByArrivalDateDesc().map(MarketPrice::getArrivalDate).orElse(null);
        return new Status(fetcher.isConfigured(), fetcher.isRunning(), prices.count(), latest,
                logs.findTop10ByOrderByStartedAtDesc());
    }

    @PostMapping("/refresh")
    public Map<String, Object> refresh() {
        if (!fetcher.isConfigured()) {
            return Map.of("started", false, "message", "DATA_GOV_API_KEY is not set in backend/.env");
        }
        boolean started = fetcher.startInBackground("admin");
        return Map.of("started", started,
                "message", started ? "Fetching prices in the background. This takes about a minute."
                        : "A fetch is already running.");
    }

    @GetMapping("/latest")
    public List<CropPrice> latest() {
        List<Crop> all = crops.findAll(Sort.by("name"));
        Map<String, PriceQuote> quotes = priceService.quotes(all, null);
        List<CropPrice> out = new ArrayList<>();
        for (Crop c : all) {
            out.add(new CropPrice(c.getName(), c.getMarketNames(), c.isActive(), c.getPricePerQ(),
                    quotes.get(c.getName())));
        }
        return out;
    }
}
