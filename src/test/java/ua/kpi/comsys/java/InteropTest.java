package ua.kpi.comsys.java;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import ua.kpi.comsys.polyglot.java.ConversionRequest;
import ua.kpi.comsys.polyglot.java.JavaRateRepository;
import ua.kpi.comsys.polyglot.kotlin.CurrencyRiskProcessor;
import ua.kpi.comsys.polyglot.kotlin.RepositoryExtensionsKt;

/** Checks the ABI of the Kotlin module as seen from Java. */
class InteropTest {

    private static final List<ConversionRequest> UNKNOWN =
            List.of(new ConversionRequest("AAA", "BBB", new BigDecimal("100")));

    @Test
    void callsExtensionAsStaticMethod() {
        assertEquals("[PROVIDER: FX-RISK-25]",
                RepositoryExtensionsKt.formattedHeader(new JavaRateRepository()));
    }

    @Test
    void usesDefaultArguments() {
        try (var processor = CurrencyRiskProcessor.create()) {
            assertAmount("101", processor.convertBatchAsync(UNKNOWN).join());
            assertAmount("202",
                    processor.convertBatchAsync(UNKNOWN, new BigDecimal("2")).join());
            assertAmount("303",
                    processor.convertBatchAsync(UNKNOWN, new BigDecimal("3"), "VIP").join());
        }
    }

    @Test
    void declaresAndThrowsIllegalArgumentException() throws NoSuchMethodException {
        var method = CurrencyRiskProcessor.class.getMethod("convertBatchAsync", List.class);
        var full = CurrencyRiskProcessor.class.getMethod(
                "convertBatchAsync", List.class, BigDecimal.class, String.class);
        assertEquals(true, Arrays.asList(full.getExceptionTypes())
                .contains(IllegalArgumentException.class));
        assertEquals("convertBatchAsync", method.getName());
        try (var processor = CurrencyRiskProcessor.create()) {
            assertThrows(IllegalArgumentException.class,
                    () -> processor.convertBatchAsync(UNKNOWN, BigDecimal.ZERO));
            assertThrows(IllegalArgumentException.class,
                    () -> processor.convertBatchAsync(UNKNOWN, BigDecimal.ONE, " "));
        }
    }

    @Test
    void rejectsCallsAfterClose() {
        var processor = CurrencyRiskProcessor.create();
        processor.close();
        assertThrows(IllegalStateException.class, () -> processor.convertBatchAsync(UNKNOWN));
    }

    private static void assertAmount(String expected, List<BigDecimal> actual) {
        assertEquals(1, actual.size());
        assertEquals(0, new BigDecimal(expected).compareTo(actual.getFirst()));
    }
}
