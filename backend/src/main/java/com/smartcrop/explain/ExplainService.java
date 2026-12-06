package com.smartcrop.explain;

import com.smartcrop.chat.GeminiClient;
import com.smartcrop.prices.PriceService.PriceQuote;
import com.smartcrop.recommend.RecommendRequest;
import com.smartcrop.recommend.RecommendResponse;
import com.smartcrop.recommend.RecommendService;
import com.smartcrop.scoring.CropResult;
import com.smartcrop.scoring.ScoringEngine;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * Writes a short plain-English explanation of one crop's result. The score is
 * recalculated here by the formula; the AI only puts those facts into words.
 */
@Service
public class ExplainService {

    public record Explanation(String crop, String text, String model) {
    }

    private static final Logger log = LoggerFactory.getLogger(ExplainService.class);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    private static final String SYSTEM = """
            You explain SmartCrop results to Indian farmers in simple English.
            Use ONLY the facts given. Do not add any new numbers, crop facts or advice that is not in the facts.
            Do not change the score, rating or rank. Do not give fertiliser doses or pesticide names.
            Write 80 to 130 words in 3 short paragraphs:
            1. The result and the main reasons for it.
            2. The weak points and the biggest risk.
            3. One practical next step that follows from the facts (for example, if the crop is over budget,
               mention how many acres the budget can cover).
            End with this sentence: Please check with your local agriculture officer before deciding.
            Plain text only, no headings, no bullet points, no markdown.
            """;

    private final RecommendService recommend;
    private final GeminiClient gemini;
    private final int maxPerHour;
    private final Map<String, Deque<Instant>> recent = new ConcurrentHashMap<>();

    public ExplainService(RecommendService recommend, GeminiClient gemini,
                          @Value("${app.ai.max-questions-per-hour}") int maxPerHour) {
        this.recommend = recommend;
        this.gemini = gemini;
        this.maxPerHour = maxPerHour;
    }

    public Explanation explain(RecommendRequest farm, String cropName, String userEmail) {
        if (!gemini.isConfigured()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Explanations are not set up yet (GEMINI_API_KEY is missing).");
        }
        checkRate(userEmail);
        RecommendResponse all = recommend.recommend(farm);
        CropResult crop = all.results().stream()
                .filter(r -> r.name().equalsIgnoreCase(cropName.trim()))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Crop not found"));
        String facts = facts(farm, crop, all);
        try {
            String text = gemini.generate(SYSTEM, "Facts:\n" + facts).strip();
            if (text.isEmpty()) {
                throw new IllegalStateException("Empty reply");
            }
            return new Explanation(crop.name(), text, gemini.chatModel());
        } catch (RuntimeException e) {
            log.warn("Explain failed: {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The explanation service is busy right now. Please try again in a minute.");
        }
    }

    static String facts(RecommendRequest farm, CropResult c, RecommendResponse all) {
        StringBuilder sb = new StringBuilder();
        sb.append("Farm: ").append(ScoringEngine.soilName(farm.soil())).append(" soil, ")
                .append(ScoringEngine.seasonName(farm.season())).append(" season, ")
                .append(farm.water()).append(" water, ").append(farm.irrigation()).append(" irrigation, ")
                .append(num(farm.areaAcres())).append(" acres, budget ").append(ScoringEngine.rupees(farm.budget()));
        if (farm.district() != null && !farm.district().isBlank()) {
            sb.append(", ").append(farm.district().trim()).append(" district");
        }
        sb.append(".\n");
        sb.append("Crop: ").append(c.name()).append(". Rank ").append(c.rank()).append(" of ")
                .append(all.totalCrops()).append(". Score ").append(c.score()).append(" out of 100. Rating: ")
                .append(c.rating()).append(". Fits all limits: ").append(c.feasible() ? "yes" : "no").append(".\n");
        for (CropResult.Blocker b : c.blockers()) {
            sb.append("Blocked (").append(b.tag()).append("): ").append(b.reason()).append('\n');
        }
        sb.append("Factors (score out of 100, weight, points earned, reason):\n");
        for (CropResult.Factor f : c.factors()) {
            sb.append("- ").append(f.label()).append(": ").append(f.score()).append(", weight ").append(f.weight())
                    .append(", ").append(f.points()).append(" points. ").append(f.reason()).append('\n');
        }
        CropResult.Economics e = c.economics();
        sb.append("Money: total cost ").append(ScoringEngine.rupees(e.cost()))
                .append("; expected income ").append(ScoringEngine.rupees(e.revenue()))
                .append(" (").append(num(e.yieldQuintals())).append(" quintals at ")
                .append(ScoringEngine.rupees(e.pricePerQuintal())).append(" per quintal)")
                .append("; expected profit ").append(ScoringEngine.rupees(e.profit()))
                .append("; profit range ").append(ScoringEngine.rupees(e.profitLow())).append(" to ")
                .append(ScoringEngine.rupees(e.profitHigh())).append(" if the price moves by ")
                .append(e.priceSwingPct()).append(" percent.\n");
        PriceQuote q = all.prices() == null ? null : all.prices().get(c.name());
        if (q != null) {
            sb.append("Price used: ").append(ScoringEngine.rupees(q.pricePerQ())).append(" per quintal from ")
                    .append(q.label());
            if (q.date() != null) {
                sb.append(", ").append(q.date().format(DATE)).append(" (").append(q.markets()).append(" markets)");
            }
            sb.append(".\n");
        }
        sb.append("Risks: ").append(c.risk().entrySet().stream()
                .map(r -> r.getKey() + " " + r.getValue().level() + " (" + r.getValue().reason() + ")")
                .collect(Collectors.joining("; "))).append(".\n");
        sb.append("Days from sowing to harvest: about ").append(c.durationDays()).append(".\n");
        sb.append("Crops that fit this farm: ").append(all.feasibleCount()).append(" of ").append(all.totalCrops())
                .append(". Top three: ").append(all.results().stream().limit(3)
                        .map(r -> r.name() + " (" + r.score() + (r.feasible() ? "" : ", blocked") + ")")
                        .collect(Collectors.joining(", "))).append(".\n");
        return sb.toString();
    }

    private void checkRate(String userEmail) {
        Deque<Instant> times = recent.computeIfAbsent(userEmail, k -> new ArrayDeque<>());
        synchronized (times) {
            Instant cutoff = Instant.now().minus(Duration.ofHours(1));
            while (!times.isEmpty() && times.peekFirst().isBefore(cutoff)) {
                times.pollFirst();
            }
            if (times.size() >= maxPerHour) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                        "You have asked for " + maxPerHour + " explanations in the last hour. Please try again later.");
            }
            times.addLast(Instant.now());
        }
    }

    private static String num(double v) {
        return v == Math.rint(v) ? Long.toString((long) v) : Double.toString(v);
    }
}
