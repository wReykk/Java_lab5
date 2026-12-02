package ua.kpi.comsys.polyglot.kotlin

import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import ua.kpi.comsys.polyglot.java.ConversionRequest
import ua.kpi.comsys.polyglot.java.JavaRateRepository
import java.math.BigDecimal
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.system.measureTimeMillis

class CurrencyRiskProcessorTest {
    private class RecordingRepository : JavaRateRepository() {
        val virtual = ConcurrentLinkedQueue<Boolean>()

        override fun findExchangeRate(
            from: String,
            to: String,
        ): BigDecimal? {
            virtual.add(Thread.currentThread().isVirtual)
            return super.findExchangeRate(from, to)
        }
    }

    private fun request(
        from: String,
        amount: Int,
    ) = ConversionRequest(from, "UAH", BigDecimal(amount))

    @Test
    fun `applies rate, fallback and fee keeping the order`() =
        runBlocking {
            CurrencyRiskProcessor(JavaRateRepository()).use { processor ->
                val requests = listOf(request("USD", 10), request("XXX", 10))
                val result = processor.processBatchConversions(requests, BigDecimal(2))

                assertEquals(listOf("419.15", "20.20"), result.map { it.setScale(2).toPlainString() })
            }
        }

    @Test
    fun `processes requests in parallel on virtual threads`() =
        runBlocking {
            val repository = RecordingRepository()
            CurrencyRiskProcessor(repository).use { processor ->
                val elapsed =
                    measureTimeMillis {
                        processor.processBatchConversions(List(100) { request("USD", 1) }, BigDecimal.ONE)
                    }

                // Sequential execution would take at least 15 seconds
                assertTrue(elapsed < 3_000, "took $elapsed ms")
                assertEquals(100, repository.virtual.size)
                assertTrue(repository.virtual.all { it })
            }
        }

    @Test
    fun `returns empty list for empty batch`() =
        runBlocking {
            CurrencyRiskProcessor(JavaRateRepository()).use {
                assertTrue(it.processBatchConversions(emptyList(), BigDecimal.ONE).isEmpty())
            }
        }
}
