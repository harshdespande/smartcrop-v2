package com.smartcrop.prices;

import com.smartcrop.crop.Crop;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Picks the price used for each crop. Order: farmer's district, then the state,
 * then all of India (median of mandi modal prices on the latest date within the
 * age limit), and finally the indicative price stored in the crop table.
 */
@Service
public class PriceService {

    public record PriceQuote(double pricePerQ, String basis, String label, LocalDate date, int markets) {
    }

    private final MarketPriceRepository prices;
    private final String state;
    private final int maxAgeDays;

    public PriceService(MarketPriceRepository prices,
                        @Value("${app.prices.state}") String state,
                        @Value("${app.prices.max-age-days}") int maxAgeDays) {
        this.prices = prices;
        this.state = state;
        this.maxAgeDays = maxAgeDays;
    }

    public Map<String, PriceQuote> quotes(List<Crop> crops, String district) {
        Set<String> allNames = new HashSet<>();
        for (Crop c : crops) {
            allNames.addAll(PriceMath.names(c.getMarketNames()));
        }
        LocalDate since = LocalDate.now(ZoneId.of("Asia/Kolkata")).minusDays(maxAgeDays);
        List<MarketPrice> rows = allNames.isEmpty() ? List.of()
                : prices.findByCommodityInAndArrivalDateGreaterThanEqual(allNames, since);
        boolean hasDistrict = district != null && !district.isBlank();

        Map<String, PriceQuote> out = new LinkedHashMap<>();
        for (Crop crop : crops) {
            Set<String> names = new HashSet<>();
            for (String n : PriceMath.names(crop.getMarketNames())) {
                names.add(n.toLowerCase(Locale.ROOT));
            }
            List<MarketPrice> mine = rows.stream()
                    .filter(r -> names.contains(r.getCommodity().toLowerCase(Locale.ROOT)))
                    .toList();
            List<MarketPrice> inState = mine.stream().filter(r -> state.equalsIgnoreCase(r.getState())).toList();

            PriceQuote quote = null;
            if (hasDistrict) {
                quote = pick(inState.stream().filter(r -> district.trim().equalsIgnoreCase(r.getDistrict())).toList(),
                        "district", district.trim() + " district mandis");
            }
            if (quote == null) {
                quote = pick(inState, "state", state + " mandis");
            }
            if (quote == null) {
                quote = pick(mine, "india", "mandis across India");
            }
            if (quote == null) {
                quote = new PriceQuote(crop.getPricePerQ(), "indicative",
                        "indicative price from the crop table (no recent mandi price)", null, 0);
            }
            out.put(crop.getName(), quote);
        }
        return out;
    }

    private static PriceQuote pick(List<MarketPrice> rows, String basis, String label) {
        if (rows.isEmpty()) {
            return null;
        }
        LocalDate latest = rows.stream().map(MarketPrice::getArrivalDate).max(Comparator.naturalOrder()).orElseThrow();
        List<Double> modal = rows.stream()
                .filter(r -> r.getArrivalDate().equals(latest))
                .map(MarketPrice::getModalPrice)
                .toList();
        return new PriceQuote(Math.round(PriceMath.median(modal)), basis, label, latest, modal.size());
    }
}
