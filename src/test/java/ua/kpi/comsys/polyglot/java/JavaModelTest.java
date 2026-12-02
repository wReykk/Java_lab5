package ua.kpi.comsys.polyglot.java;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class JavaModelTest {

    @Test
    void validatesConversionRequest() {
        assertThrows(NullPointerException.class,
                () -> new ConversionRequest(null, "UAH", BigDecimal.ONE));
        assertThrows(NullPointerException.class,
                () -> new ConversionRequest("USD", null, BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class,
                () -> new ConversionRequest("USD", "UAH", null));
        assertThrows(IllegalArgumentException.class,
                () -> new ConversionRequest("USD", "UAH", BigDecimal.ZERO));
    }

    @Test
    void returnsNullForUnknownPair() {
        JavaRateRepository repository = new JavaRateRepository();
        assertEquals(new BigDecimal("41.50"), repository.findExchangeRate("USD", "UAH"));
        assertNull(repository.findExchangeRate("USD", "JPY"));
    }
}
