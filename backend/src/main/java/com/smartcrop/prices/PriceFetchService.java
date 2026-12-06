package com.smartcrop.prices;

import com.smartcrop.crop.Crop;
import com.smartcrop.crop.CropRepository;
import com.smartcrop.prices.DataGovClient.ApiRecord;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Downloads today's mandi prices for every crop once a day and keeps the history.
 * If a download fails, the prices already saved are kept and used.
 */
@Service
public class PriceFetchService {

    private static final Logger log = LoggerFactory.getLogger(PriceFetchService.class);

    private final DataGovClient client;
    private final CropRepository crops;
    private final MarketPriceRepository prices;
    private final PriceFetchLogRepository logs;
    private final TransactionTemplate tx;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "price-fetch");
        t.setDaemon(true);
        return t;
    });

    public PriceFetchService(DataGovClient client, CropRepository crops, MarketPriceRepository prices,
                             PriceFetchLogRepository logs, TransactionTemplate tx) {
        this.client = client;
        this.crops = crops;
        this.prices = prices;
        this.logs = logs;
        this.tx = tx;
    }

    @Scheduled(cron = "${app.prices.cron}", zone = "Asia/Kolkata")
    public void daily() {
        runNow("schedule");
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        if (client.isConfigured() && !fetchedRecently()) {
            startInBackground("startup");
        }
    }

    /** True if a good fetch ran in the last 20 hours (so a PC that was off still gets fresh prices on start). */
    private boolean fetchedRecently() {
        Instant cutoff = Instant.now().minus(Duration.ofHours(20));
        return logs.findTop10ByOrderByStartedAtDesc().stream()
                .anyMatch(l -> ("OK".equals(l.getStatus()) || "PARTIAL".equals(l.getStatus()))
                        && l.getStartedAt().isAfter(cutoff));
    }

    public boolean isRunning() {
        return running.get();
    }

    public boolean isConfigured() {
        return client.isConfigured();
    }

    public boolean startInBackground(String trigger) {
        if (running.get()) {
            return false;
        }
        executor.submit(() -> runNow(trigger));
        return true;
    }

    public void runNow(String trigger) {
        if (!running.compareAndSet(false, true)) {
            return;
        }
        PriceFetchLog entry = new PriceFetchLog();
        entry.setStartedAt(Instant.now());
        entry.setRunTrigger(trigger);
        entry.setStatus("RUNNING");
        entry = logs.save(entry);
        int saved = 0;
        try {
            if (!client.isConfigured()) {
                finish(entry, "FAILED", 0, "DATA_GOV_API_KEY is not set in backend/.env");
                return;
            }
            Set<String> names = commodityNames();
            List<String> failed = new ArrayList<>();
            for (String name : names) {
                try {
                    saved += store(name, client.fetchCommodity(name));
                } catch (RuntimeException e) {
                    failed.add(name);
                    log.warn("Price fetch failed for {}: {}", name, PriceMath.hideKey(e.getMessage()));
                }
            }
            String status = failed.isEmpty() ? "OK" : failed.size() == names.size() ? "FAILED" : "PARTIAL";
            String message = failed.isEmpty()
                    ? "Fetched " + names.size() + " commodities."
                    : "Failed: " + String.join(", ", failed) + ". Older prices are kept.";
            finish(entry, status, saved, message);
            log.info("Price fetch {}: {} rows saved. {}", status, saved, message);
        } catch (RuntimeException e) {
            finish(entry, "FAILED", saved, PriceMath.hideKey(e.getMessage()));
            log.warn("Price fetch failed: {}", PriceMath.hideKey(e.getMessage()));
        } finally {
            running.set(false);
        }
    }

    private Set<String> commodityNames() {
        Set<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (Crop crop : crops.findAll()) {
            if (crop.isActive()) {
                names.addAll(PriceMath.names(crop.getMarketNames()));
            }
        }
        return names;
    }

    private int store(String name, List<ApiRecord> records) {
        Instant now = Instant.now();
        List<MarketPrice> rows = new ArrayList<>();
        for (ApiRecord r : records) {
            LocalDate date = DataGovClient.parseDate(r.arrivalDate());
            boolean sameCommodity = r.commodity() != null && r.commodity().trim().equalsIgnoreCase(name);
            if (!sameCommodity || date == null || r.modalPrice() == null || r.modalPrice() <= 0) {
                continue;
            }
            MarketPrice p = new MarketPrice();
            p.setCommodity(name);
            p.setState(trim(r.state()));
            p.setDistrict(trim(r.district()));
            p.setMarket(trim(r.market()));
            p.setVariety(trim(r.variety()));
            p.setGrade(trim(r.grade()));
            p.setArrivalDate(date);
            p.setMinPrice(r.minPrice());
            p.setMaxPrice(r.maxPrice());
            p.setModalPrice(r.modalPrice());
            p.setFetchedAt(now);
            rows.add(p);
        }
        if (rows.isEmpty()) {
            return 0;
        }
        Set<LocalDate> dates = rows.stream().map(MarketPrice::getArrivalDate).collect(Collectors.toSet());
        tx.executeWithoutResult(status -> {
            prices.deleteByCommodityAndArrivalDateIn(name, dates);
            prices.saveAll(rows);
        });
        return rows.size();
    }

    private void finish(PriceFetchLog entry, String status, int saved, String message) {
        entry.setFinishedAt(Instant.now());
        entry.setStatus(status);
        entry.setRecordsSaved(saved);
        entry.setMessage(message.length() > 1000 ? message.substring(0, 1000) : message);
        logs.save(entry);
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }
}
