package com.smartcrop.chat;

import com.smartcrop.crop.Crop;
import com.smartcrop.crop.CropRepository;
import com.smartcrop.prices.MarketPrice;
import com.smartcrop.prices.MarketPriceRepository;
import com.smartcrop.prices.PriceMath;
import com.smartcrop.prices.PriceService;
import com.smartcrop.prices.PriceService.PriceQuote;
import com.smartcrop.scoring.CropCsv;
import com.smartcrop.scoring.ScoringEngine;
import java.io.InputStream;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * Builds the chatbot knowledge base from the project itself: the help text file,
 * the crop table and the latest mandi prices, plus entries the admin adds.
 * Each entry is embedded once and embedded again only when its text changes.
 */
@Service
public class KnowledgeService {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeService.class);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    public record Draft(String key, String kind, String title, String body, String source) {
    }

    private final KnowledgeRepository entries;
    private final CropRepository crops;
    private final PriceService priceService;
    private final MarketPriceRepository priceRows;
    private final GeminiClient gemini;
    private final String state;
    private final int maxAgeDays;
    private final AtomicBoolean syncing = new AtomicBoolean(false);
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "knowledge-sync");
        t.setDaemon(true);
        return t;
    });

    public KnowledgeService(KnowledgeRepository entries, CropRepository crops, PriceService priceService,
                            MarketPriceRepository priceRows, GeminiClient gemini,
                            @Value("${app.prices.state}") String state,
                            @Value("${app.prices.max-age-days}") int maxAgeDays) {
        this.entries = entries;
        this.crops = crops;
        this.priceService = priceService;
        this.priceRows = priceRows;
        this.gemini = gemini;
        this.state = state;
        this.maxAgeDays = maxAgeDays;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        startSync();
    }

    @Scheduled(cron = "${app.ai.knowledge-cron}", zone = "Asia/Kolkata")
    public void daily() {
        startSync();
    }

    public boolean isSyncing() {
        return syncing.get();
    }

    public boolean startSync() {
        if (syncing.get()) {
            return false;
        }
        executor.submit(this::sync);
        return true;
    }

    public void sync() {
        if (!syncing.compareAndSet(false, true)) {
            return;
        }
        try {
            List<Draft> drafts = new ArrayList<>();
            drafts.addAll(staticDrafts());
            drafts.addAll(cropDrafts());
            drafts.addAll(priceDrafts());

            Map<String, KnowledgeEntry> existing = entries.findAll().stream()
                    .collect(Collectors.toMap(KnowledgeEntry::getEntryKey, Function.identity()));
            Set<String> wanted = new HashSet<>();
            int changed = 0;
            for (Draft d : drafts) {
                wanted.add(d.key());
                KnowledgeEntry e = existing.getOrDefault(d.key(), new KnowledgeEntry());
                e.setEntryKey(d.key());
                if (apply(e, d.kind(), d.title(), d.body(), d.source(), true)) {
                    changed++;
                }
                entries.save(e);
            }
            for (KnowledgeEntry e : existing.values()) {
                boolean auto = !e.getEntryKey().startsWith("custom:");
                if (auto && e.isActive() && !wanted.contains(e.getEntryKey())) {
                    e.setActive(false);
                    entries.save(e);
                }
            }
            int embedded = embedMissing();
            log.info("Knowledge base synced: {} entries, {} changed, {} embedded", drafts.size(), changed, embedded);
        } catch (RuntimeException e) {
            log.warn("Knowledge sync failed: {}", e.getMessage());
        } finally {
            syncing.set(false);
        }
    }

    /** Sets the fields; returns true and clears the embedding if the text changed. */
    private boolean apply(KnowledgeEntry e, String kind, String title, String body, String source, boolean active) {
        e.setKind(kind);
        e.setTitle(title);
        e.setBody(body);
        e.setSource(source);
        e.setActive(active);
        String hash = VectorMath.sha256(title + "\n" + body);
        if (!hash.equals(e.getContentHash())) {
            e.setContentHash(hash);
            e.setEmbedding(null);
            e.setUpdatedAt(Instant.now());
            return true;
        }
        return false;
    }

    public int embedMissing() {
        if (!gemini.isConfigured()) {
            return 0;
        }
        List<KnowledgeEntry> todo = entries.findByActiveTrue().stream()
                .filter(e -> e.getEmbedding() == null || !gemini.embedModel().equals(e.getEmbeddingModel()))
                .toList();
        if (todo.isEmpty()) {
            return 0;
        }
        List<float[]> vectors = gemini.embed(todo.stream().map(e -> e.getTitle() + "\n" + e.getBody()).toList(),
                "RETRIEVAL_DOCUMENT");
        for (int i = 0; i < todo.size(); i++) {
            KnowledgeEntry e = todo.get(i);
            e.setEmbedding(VectorMath.toBytes(vectors.get(i)));
            e.setEmbeddingModel(gemini.embedModel());
            entries.save(e);
        }
        return todo.size();
    }

    public KnowledgeEntry saveCustom(Long id, String title, String body, String source, boolean active) {
        KnowledgeEntry e;
        if (id == null) {
            e = new KnowledgeEntry();
            e.setEntryKey("custom:" + UUID.randomUUID());
        } else {
            e = entries.findById(id)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Entry not found"));
            if (!e.getEntryKey().startsWith("custom:")) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Built-in entries are made from the crop table, prices or help file and cannot be edited here");
            }
        }
        apply(e, "CUSTOM", title.trim(), body.trim(), source == null || source.isBlank() ? "Admin" : source.trim(),
                active);
        e = entries.save(e);
        try {
            embedMissing();
        } catch (RuntimeException ex) {
            log.warn("Could not embed entry now, will retry at the next sync: {}", ex.getMessage());
        }
        return entries.findById(e.getId()).orElse(e);
    }

    private List<Draft> staticDrafts() {
        try (InputStream in = new ClassPathResource("data/knowledge.md").getInputStream()) {
            return KnowledgeText.parse(in).stream()
                    .map(s -> new Draft(s.key(), s.kind(), s.title(), s.body(), "SmartCrop help pages"))
                    .toList();
        } catch (Exception e) {
            log.warn("Could not read data/knowledge.md: {}", e.getMessage());
            return List.of();
        }
    }

    private List<Draft> cropDrafts() {
        List<Draft> out = new ArrayList<>();
        for (Crop c : crops.findAll(Sort.by("name"))) {
            if (!c.isActive()) {
                continue;
            }
            String body = c.getName()
                    + (c.getMarathiName() != null ? " (Marathi: " + c.getMarathiName() + ")" : "") + ". "
                    + "Ideal soils: " + soils(c.getIdealSoils()) + ". "
                    + "Suitable but not ideal soils: " + soils(c.getOkSoils()) + ". "
                    + "Seasons: " + seasons(c.getSeasons()) + ". "
                    + "Comfortable temperature: " + num(c.getTempMin()) + " to " + num(c.getTempMax()) + "°C. "
                    + "Water need: " + c.getWaterNeed() + ". "
                    + "Typical cost: " + ScoringEngine.rupees(c.getCostPerAcre()) + " per acre. "
                    + "Typical yield: " + num(c.getYieldQPerAcre()) + " quintals per acre. "
                    + "Indicative price: " + ScoringEngine.rupees(c.getPricePerQ()) + " per quintal. "
                    + "Market demand: " + c.getDemand() + ". "
                    + "Price volatility: " + c.getPriceVolatility() + ". "
                    + "Weather sensitivity: " + c.getWeatherSensitivity() + ". "
                    + "Time from sowing to harvest: about " + c.getDurationDays() + " days. "
                    + "These figures are indicative. Source: " + (c.getSource() == null ? "not given" : c.getSource())
                    + (c.getSourceYear() == null ? "" : ", year " + c.getSourceYear()) + ".";
            out.add(new Draft("crop:" + c.getName(), "CROP", "Crop facts: " + c.getName(), body,
                    "SmartCrop crop table"));
        }
        return out;
    }

    private List<Draft> priceDrafts() {
        List<Crop> active = crops.findAll(Sort.by("name")).stream().filter(Crop::isActive).toList();
        if (active.isEmpty()) {
            return List.of();
        }
        Map<String, PriceQuote> quotes = priceService.quotes(active, null);
        Set<String> allNames = new HashSet<>();
        active.forEach(c -> allNames.addAll(PriceMath.names(c.getMarketNames())));
        LocalDate since = LocalDate.now(ZoneId.of("Asia/Kolkata")).minusDays(maxAgeDays);
        List<MarketPrice> rows = allNames.isEmpty() ? List.of()
                : priceRows.findByCommodityInAndArrivalDateGreaterThanEqual(allNames, since);

        List<Draft> out = new ArrayList<>();
        for (Crop c : active) {
            PriceQuote q = quotes.get(c.getName());
            String title = "Mandi price: " + c.getName();
            String body;
            String source;
            if (q == null || "indicative".equals(q.basis())) {
                body = "No mandi price for " + c.getName() + " was found in the last " + maxAgeDays
                        + " days. SmartCrop uses the indicative price of " + ScoringEngine.rupees(c.getPricePerQ())
                        + " per quintal from the crop table.";
                source = "SmartCrop crop table";
            } else {
                body = "Latest mandi price of " + c.getName() + ": " + ScoringEngine.rupees(q.pricePerQ())
                        + " per quintal. This is the median modal price of " + q.markets() + " market"
                        + (q.markets() == 1 ? "" : "s") + " in " + q.label() + " on " + q.date().format(DATE) + ".";
                if ("state".equals(q.basis())) {
                    body += districtLine(c, rows, q.date());
                }
                body += " Mandi prices change every day. The indicative price in the crop table is "
                        + ScoringEngine.rupees(c.getPricePerQ()) + " per quintal.";
                source = "data.gov.in (Agmarknet), " + q.date().format(DATE);
            }
            out.add(new Draft("price:" + c.getName(), "PRICE", title, body, source));
        }
        return out;
    }

    private String districtLine(Crop c, List<MarketPrice> rows, LocalDate date) {
        Set<String> names = new HashSet<>();
        PriceMath.names(c.getMarketNames()).forEach(n -> names.add(n.toLowerCase(Locale.ROOT)));
        Map<String, List<Double>> byDistrict = new TreeMap<>();
        for (MarketPrice r : rows) {
            if (names.contains(r.getCommodity().toLowerCase(Locale.ROOT)) && state.equalsIgnoreCase(r.getState())
                    && date.equals(r.getArrivalDate()) && r.getDistrict() != null) {
                byDistrict.computeIfAbsent(r.getDistrict(), k -> new ArrayList<>()).add(r.getModalPrice());
            }
        }
        if (byDistrict.isEmpty()) {
            return "";
        }
        String list = byDistrict.entrySet().stream()
                .map(e -> e.getKey() + " " + ScoringEngine.rupees(Math.round(PriceMath.median(e.getValue()))))
                .collect(Collectors.joining(", "));
        return " District medians on that date: " + list + ".";
    }

    private static String soils(String list) {
        List<String> names = CropCsv.list(list).stream().map(ScoringEngine::soilName).toList();
        return names.isEmpty() ? "none" : String.join(", ", names);
    }

    private static String seasons(String list) {
        return CropCsv.list(list).stream().map(ScoringEngine::seasonName).collect(Collectors.joining(", "));
    }

    private static String num(double v) {
        return v == Math.rint(v) ? Long.toString((long) v) : Double.toString(v);
    }
}
