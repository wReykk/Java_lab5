package ua.kpi.comsys.java;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import ua.kpi.comsys.polyglot.java.ConversionRequest;
import ua.kpi.comsys.polyglot.java.JavaRateRepository;
import ua.kpi.comsys.polyglot.kotlin.CurrencyRiskProcessor;
import ua.kpi.comsys.polyglot.kotlin.RepositoryExtensionsKt;

/** Demonstrates calling the Kotlin service from Java. */
public final class HybridApp {

    private HybridApp() {
    }

    public static void main(String[] args) {
        System.out.println("=== Java 25 - Kotlin Polyglot Interop Application ===");

        var repo = new JavaRateRepository();

        String badge = RepositoryExtensionsKt.formattedHeader(repo);
        System.out.println("Extension Result: " + badge);

        try (var service = CurrencyRiskProcessor.create(repo)) {
            List<ConversionRequest> requests = List.of(
                    new ConversionRequest("USD", "UAH", new BigDecimal("100")),
                    new ConversionRequest("EUR", "USD", new BigDecimal("250")),
                    new ConversionRequest("USD", "JPY", new BigDecimal("10")));

            CompletableFuture<List<BigDecimal>> future = service.convertBatchAsync(requests);
            System.out.println("Processed result; " + future.join());

            System.out.println("VIP with fallback rate 150: "
                    + service.convertBatchAsync(requests, new BigDecimal("150"), "VIP").join());

            try {
                service.convertBatchAsync(requests, BigDecimal.ZERO);
            } catch (IllegalArgumentException e) {
                System.out.println("Rejected: " + e.getMessage());
            }
        }
    }
}
