package com.smartcrop.prices;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Reads the "Current Daily Price of Various Commodities from Various Markets (Mandi)" dataset. */
@Component
public class DataGovClient {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final int PAGE_SIZE = 1000;
    private static final int MAX_RECORDS = 20000;
    private static final int TRIES = 3;

    private final RestClient http;
    private final String apiKey;
    private final String resourceId;

    public DataGovClient(@Value("${app.prices.api-key:}") String apiKey,
                         @Value("${app.prices.resource-id}") String resourceId) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(10));
        factory.setReadTimeout(Duration.ofSeconds(60));
        this.http = RestClient.builder().requestFactory(factory).build();
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.resourceId = resourceId;
    }

    public boolean isConfigured() {
        return !apiKey.isEmpty() && !apiKey.equals("CHANGE_ME");
    }

    /** All of today's records for one commodity (all states), page by page. */
    public List<ApiRecord> fetchCommodity(String commodity) {
        List<ApiRecord> all = new ArrayList<>();
        int offset = 0;
        while (offset < MAX_RECORDS) {
            ApiResponse page = getWithRetry(commodity, offset);
            List<ApiRecord> records = page.records() == null ? List.of() : page.records();
            all.addAll(records);
            offset += records.size();
            boolean lastPage = records.size() < PAGE_SIZE || (page.total() != null && offset >= page.total());
            if (records.isEmpty() || lastPage) {
                break;
            }
        }
        return all;
    }

    private ApiResponse getWithRetry(String commodity, int offset) {
        RuntimeException last = null;
        for (int attempt = 1; attempt <= TRIES; attempt++) {
            try {
                return get(commodity, offset);
            } catch (RuntimeException e) {
                last = e;
                sleep(2000L * attempt);
            }
        }
        throw new IllegalStateException("data.gov.in failed after " + TRIES + " tries: "
                + PriceMath.hideKey(last.getClass().getSimpleName() + ": " + last.getMessage()));
    }

    private ApiResponse get(String commodity, int offset) {
        String url = "https://api.data.gov.in/resource/" + resourceId
                + "?api-key=" + enc(apiKey)
                + "&format=json&offset=" + offset + "&limit=" + PAGE_SIZE
                + "&" + enc("filters[commodity]") + "=" + enc(commodity);
        ApiResponse body = http.get().uri(URI.create(url)).retrieve().body(ApiResponse.class);
        if (body == null) {
            throw new IllegalStateException("Empty response");
        }
        return body;
    }

    public static LocalDate parseDate(String value) {
        if (value == null) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim(), DATE);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static String enc(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ApiResponse(Integer total, Integer count, List<ApiRecord> records) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ApiRecord(
            String state,
            String district,
            String market,
            String commodity,
            String variety,
            String grade,
            @JsonProperty("arrival_date") String arrivalDate,
            @JsonProperty("min_price") Double minPrice,
            @JsonProperty("max_price") Double maxPrice,
            @JsonProperty("modal_price") Double modalPrice) {
    }
}
