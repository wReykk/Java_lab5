package ua.kpi.comsys.polyglot.java;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import org.jspecify.annotations.Nullable;

/** In-memory exchange rate repository that imitates a blocking database. */
public class JavaRateRepository {

    public static final String MODULE_CODE = "FX-RISK-25";

    private static final long MIN_DELAY_MS = 150;
    private static final long MAX_DELAY_MS = 250;

    private final Map<String, BigDecimal> rates = Map.of(
            key("USD", "UAH"), new BigDecimal("41.50"),
            key("EUR", "UAH"), new BigDecimal("45.20"),
            key("GBP", "UAH"), new BigDecimal("52.80"),
            key("USD", "EUR"), new BigDecimal("0.92"),
            key("EUR", "USD"), new BigDecimal("1.09"),
            key("GBP", "USD"), new BigDecimal("1.27"));

    /** Returns the rate of the pair, or {@code null} if the pair is unknown. */
    public @Nullable BigDecimal findExchangeRate(String from, String to) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        simulateQuery();
        return rates.get(key(from, to));
    }

    /** Returns the fee policy of the client tier; never {@code null}. */
    public RateFeePolicy getFeePolicy(String clientTier) {
        // implementation should stay as is
        return new RateFeePolicy(new BigDecimal("0.01"), "VIP".equalsIgnoreCase(clientTier));
    }

    private static String key(String from, String to) {
        return from + "/" + to;
    }

    private static void simulateQuery() {
        try {
            Thread.sleep(ThreadLocalRandom.current().nextLong(MIN_DELAY_MS, MAX_DELAY_MS + 1));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Rate query interrupted", e);
        }
    }
}
