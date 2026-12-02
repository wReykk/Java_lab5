package ua.kpi.comsys.polyglot.java;

import java.math.BigDecimal;
import java.util.Objects;

/** Request to convert a positive amount from one currency to another. */
public record ConversionRequest(String sourceCurrency, String targetCurrency, BigDecimal amount) {

    public ConversionRequest {
        Objects.requireNonNull(sourceCurrency, "Source currency required");
        Objects.requireNonNull(targetCurrency, "Target currency required");
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }
    }
}
