package cm.naxa.naxaservices

import cm.naxa.naxaservices.data.LocalAccountingEntry
import cm.naxa.naxaservices.data.LocalManagementRecord
import cm.naxa.naxaservices.data.LocalSale
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.withContext

internal data class PerformanceInputs(
    val sales: List<LocalSale>,
    val accounting: List<LocalAccountingEntry>,
    val objectives: List<LocalManagementRecord>,
    val supplierPayablesXaf: Long,
    val lowStockCount: Int,
)

internal data class PerformanceSnapshot(
    val dashboard: PerformanceDashboard,
    val channels: List<Long>,
    val measuredAt: Long,
)

internal suspend fun computePerformanceSnapshot(
    inputs: PerformanceInputs,
    measuredAt: Long,
    zone: ZoneId,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
): PerformanceSnapshot = withContext(dispatcher) {
    val start = Instant.ofEpochMilli(measuredAt).atZone(zone).toLocalDate()
        .withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val channels = LongArray(3)
    inputs.sales.forEach { sale ->
        if (sale.status == "confirmed" && sale.totalXaf > 0 && sale.createdAtMillis in start..measuredAt) {
            val index = when (sale.paymentMethod) {
                "cash" -> 0
                "mobile_money" -> 1
                else -> 2
            }
            channels[index] += sale.totalXaf
        }
    }
    PerformanceSnapshot(
        NaxaPerformanceEngine.analyze(
            inputs.sales, inputs.accounting, inputs.objectives, inputs.supplierPayablesXaf,
            inputs.lowStockCount, measuredAt, zone,
        ),
        channels.toList(),
        measuredAt,
    )
}

@OptIn(ExperimentalCoroutinesApi::class)
internal fun Flow<PerformanceInputs>.latestPerformance(
    zone: ZoneId,
    clock: () -> Long = System::currentTimeMillis,
    calculate: suspend (PerformanceInputs, Long, ZoneId) -> PerformanceSnapshot =
        { inputs, measuredAt, siteZone -> computePerformanceSnapshot(inputs, measuredAt, siteZone) },
): Flow<PerformanceSnapshot> = mapLatest { input -> calculate(input, clock(), zone) }
