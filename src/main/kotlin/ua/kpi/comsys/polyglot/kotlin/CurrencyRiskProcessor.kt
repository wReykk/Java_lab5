package ua.kpi.comsys.polyglot.kotlin

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExecutorCoroutineDispatcher
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.future.future
import kotlinx.coroutines.isActive
import kotlinx.coroutines.runInterruptible
import ua.kpi.comsys.polyglot.java.ConversionRequest
import ua.kpi.comsys.polyglot.java.JavaRateRepository
import java.math.BigDecimal
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors

/** Converts batches of amounts in parallel on virtual threads. */
class CurrencyRiskProcessor(
    private val repository: JavaRateRepository,
) : AutoCloseable {
    @Suppress("PrivatePropertyName") // name is fixed by the specification
    private val LoomDispatcher: ExecutorCoroutineDispatcher =
        Executors.newVirtualThreadPerTaskExecutor().asCoroutineDispatcher()

    private val scope = CoroutineScope(SupervisorJob() + LoomDispatcher)

    /** Returns converted amounts with the fee, in the order of [requests]. */
    suspend fun processBatchConversions(
        requests: List<ConversionRequest>,
        fallbackRate: BigDecimal,
        clientTier: String = DEFAULT_TIER,
    ): List<BigDecimal> =
        coroutineScope {
            val feePolicy = repository.getFeePolicy(clientTier)
            val feeMultiplier = BigDecimal.ONE.add(feePolicy.feePercent())

            requests
                .map { request ->
                    async(LoomDispatcher) {
                        // The explicit non-null type makes the null handling mandatory
                        val rate: BigDecimal =
                            runInterruptible {
                                repository.findExchangeRate(request.sourceCurrency(), request.targetCurrency())
                            } ?: fallbackRate
                        request.amount().multiply(rate).multiply(feeMultiplier)
                    }
                }.awaitAll()
        }

    /**
     * Java-friendly variant of [processBatchConversions].
     *
     * @throws IllegalArgumentException if the fallback rate is not positive or the tier is blank
     * @throws IllegalStateException if the processor is closed
     */
    @JvmOverloads
    @Throws(IllegalArgumentException::class)
    fun convertBatchAsync(
        requests: List<ConversionRequest>,
        fallbackRate: BigDecimal = BigDecimal.ONE,
        clientTier: String = DEFAULT_TIER,
    ): CompletableFuture<List<BigDecimal>> {
        require(fallbackRate.signum() > 0) { "Fallback rate must be positive" }
        require(clientTier.isNotBlank()) { "Client tier must not be blank" }
        check(scope.isActive) { "Processor is closed" }
        val batch = requests.toList()
        return scope.future { processBatchConversions(batch, fallbackRate, clientTier) }
    }

    /** Cancels unfinished conversions and releases the dispatcher. */
    override fun close() {
        scope.cancel()
        LoomDispatcher.close()
    }

    companion object {
        const val DEFAULT_TIER: String = "STANDARD"

        /** Callable from Java as `CurrencyRiskProcessor.create()`, without `.Companion`. */
        @JvmStatic
        @JvmOverloads
        @JvmName("create")
        fun createProcessor(repository: JavaRateRepository = JavaRateRepository()): CurrencyRiskProcessor =
            CurrencyRiskProcessor(repository)
    }
}
