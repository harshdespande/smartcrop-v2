package com.smartcrop.prices;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class PriceMathTest {

    @Test
    void medianOfOddCount() {
        assertEquals(3100.0, PriceMath.median(List.of(2800.0, 3100.0, 3500.0)));
    }

    @Test
    void medianOfEvenCountIsAverageOfMiddleTwo() {
        assertEquals(2950.0, PriceMath.median(List.of(3100.0, 2800.0)));
    }

    @Test
    void medianIgnoresZeroAndMissingPrices() {
        assertEquals(2800.0, PriceMath.median(Arrays.asList(0.0, null, 2800.0)));
    }

    @Test
    void medianIsNotPulledByOneOutlier() {
        assertEquals(3000.0, PriceMath.median(List.of(2900.0, 3000.0, 3100.0, 90000.0, 2950.0)));
    }

    @Test
    void apiKeyIsHiddenInMessages() {
        String msg = "I/O error on GET request for \"https://api.data.gov.in/resource/x?api-key=579b464abc&format=json\"";
        String safe = PriceMath.hideKey(msg);
        assertFalse(safe.contains("579b464abc"));
        assertTrue(safe.contains("api-key=***&format=json"));
    }

    @Test
    void namesAreSplitTrimmedAndUnique() {
        assertEquals(List.of("Bhindi(Ladies Finger)", "Ladies Finger"),
                PriceMath.names(" Bhindi(Ladies Finger) | Ladies Finger, ladies finger ,"));
        assertEquals(List.of(), PriceMath.names(null));
    }
}
