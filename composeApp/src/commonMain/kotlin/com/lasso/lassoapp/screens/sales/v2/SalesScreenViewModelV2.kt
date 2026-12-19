package com.lasso.lassoapp.screens.sales.v2

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lasso.lassoapp.data.remote.LassoApi
import com.lasso.lassoapp.data.local.session.SessionRepository
import com.lasso.lassoapp.model.SaleApiResponse
import com.lasso.lassoapp.screens.utils.RequestFailure
import com.lasso.lassoapp.screens.utils.toLocalDateTimeString
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.math.roundToLong
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

enum class SalesPeriodFilter(val label: String) {
    Today("Hoy"),
    ThisWeek("Esta semana"),
    ThisMonth("Este mes"),
    Custom("Personalizado"),
}

internal fun SalesPeriodFilter.localDateRange(today: LocalDate): ClosedRange<LocalDate>? =
    when (this) {
        SalesPeriodFilter.Today -> today..today
        SalesPeriodFilter.ThisWeek -> {
            val monday = today.minus(DatePeriod(days = today.dayOfWeek.ordinal))
            monday..monday.plus(DatePeriod(days = 6))
        }
        SalesPeriodFilter.ThisMonth -> LocalDate(today.year, today.month, 1)..today
        SalesPeriodFilter.Custom -> null
    }

/**
 * ViewModel for [SalesScreenV2]: period presets (Hoy / semana / mes / personalizado),
 * aggregates-driven UI, list delete, and reload after detail edits.
 */
class SalesScreenViewModelV2(
    private val lassoApi: LassoApi,
    private val sessionRepository: SessionRepository
) : ViewModel() {
    private val _state = MutableStateFlow(SalesScreenStateV2())
    val state: StateFlow<SalesScreenStateV2> = _state.asStateFlow()
    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            val session = sessionRepository.getSession()
            _state.value = _state.value.copy(
                permissionsLoaded = true, canViewSales = session?.canViewSales == true,
                isAdmin = session?.isAdmin == true,
            )
            if (_state.value.canViewSales) loadForPeriod(SalesPeriodFilter.Today)
        }
    }

    fun loadForPeriod(period: SalesPeriodFilter) {
        if (!_state.value.canViewSales || (!_state.value.isAdmin && period != SalesPeriodFilter.Today)) return
        loadJob?.cancel()
        val clearCustomDates = period != SalesPeriodFilter.Custom
        _state.value = _state.value.copy(
            periodFilter = period,
            selectedDateStart = if (clearCustomDates) null else _state.value.selectedDateStart,
            selectedDateEnd = if (clearCustomDates) null else _state.value.selectedDateEnd,
            isLoading = true,
            loadFailure = null,
            deleteFailure = null,
        )
        loadJob = viewModelScope.launch {
            try {
                applySalesResult(fetchSalesForPeriod(period))
                _state.value = _state.value.copy(isLoading = false)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _state.value = _state.value.copy(isLoading = false, loadFailure = RequestFailure("No se pudieron cargar las ventas."))
            }
        }
    }

    @OptIn(ExperimentalTime::class)
    fun applyCustomDateRange(start: Long?, end: Long?) {
        if (!_state.value.isAdmin || start == null || end == null) return
        _state.value = _state.value.copy(
            selectedDateStart = start,
            selectedDateEnd = end,
        )
        loadForPeriod(SalesPeriodFilter.Custom)
    }

    fun reloadSales() = loadForPeriod(_state.value.periodFilter)

    fun deleteSale(saleId: Int) {
        if (!_state.value.isAdmin) return
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            val message = lassoApi.deleteSale(saleId)
            if (message != null) {
                if (_state.value.selectedSale?.id == saleId) {
                    _state.value = _state.value.copy(selectedSale = null)
                }
                reloadSales()
            } else {
                _state.value = _state.value.copy(isLoading = false, deleteFailure = RequestFailure("No se pudo eliminar la venta."))
            }
        }
    }

    fun setSelectedSale(sale: SaleApiResponse) {
        if (!_state.value.isAdmin) return
        _state.value = _state.value.copy(selectedSale = sale)
    }

    fun clearSelectedSale() {
        _state.value = _state.value.copy(selectedSale = null)
    }

    fun onSalePaymentsUpdated(sale: SaleApiResponse) {
        val current = _state.value
        if (!current.canViewSales || current.sales.none { it.id == sale.id && it.partnerId == sale.partnerId }) return
        applySalesResult(current.sales.map {
            if (it.id == sale.id) sale.copy(formattedDate = sale.createdAt.toLocalDateTimeString()) else it
        })
    }

    fun Double.roundTo2Decimals(): Double {
        return (this * 100).roundToLong() / 100.0
    }

    private fun applySalesResult(sales: List<SaleApiResponse>) {
        val total = sales.sumOf { it.netTotalValue() }
        val discounts = sales.sumOf { it.discountAmountValue() }
        _state.value = _state.value.copy(
            sales = sales,
            total = total.roundTo2Decimals(),
            discounts = discounts.roundTo2Decimals(),
        )
    }

    @OptIn(ExperimentalTime::class)
    private suspend fun fetchSalesForPeriod(period: SalesPeriodFilter): List<SaleApiResponse> {
        val today = todayLocal()
        val range = period.localDateRange(today)
        if (range != null) return fetchSalesForLocalRange(range.start, range.endInclusive)

        val start = _state.value.selectedDateStart
        val end = _state.value.selectedDateEnd
        return if (start != null && end != null) fetchSalesFromPickerRange(start, end)
        else fetchSalesForLocalRange(today, today)
    }

    @OptIn(ExperimentalTime::class)
    private suspend fun fetchSalesFromPickerRange(start: Long, end: Long): List<SaleApiResponse> {
        val tz = TimeZone.currentSystemDefault()
        val startLocalDate = Instant.fromEpochMilliseconds(start).toLocalDateTime(TimeZone.UTC).date
        val endLocalDate = Instant.fromEpochMilliseconds(end).toLocalDateTime(TimeZone.UTC).date
        val startUtc = startLocalDate.atStartOfDayIn(tz).toEpochMilliseconds()
        val endUtc = endLocalDate
            .plus(1, DateTimeUnit.DAY)
            .atStartOfDayIn(tz)
            .toEpochMilliseconds()
        return lassoApi.getSalesBetweenDates(startUtc, endUtc)
            .sortedByDescending { it.id }
            .map { it.copy(formattedDate = it.createdAt.toLocalDateTimeString()) }
    }

    @OptIn(ExperimentalTime::class)
    private suspend fun fetchSalesForLocalRange(
        start: LocalDate,
        endInclusive: LocalDate
    ): List<SaleApiResponse> {
        val tz = TimeZone.currentSystemDefault()
        val startUtc = start.atStartOfDayIn(tz).toEpochMilliseconds()
        val endUtc = endInclusive
            .plus(1, DateTimeUnit.DAY)
            .atStartOfDayIn(tz)
            .toEpochMilliseconds()
        return lassoApi.getSalesBetweenDates(startUtc, endUtc)
            .sortedByDescending { it.id }
            .map { it.copy(formattedDate = it.createdAt.toLocalDateTimeString()) }
    }

    @OptIn(ExperimentalTime::class)
    private fun todayLocal(): LocalDate {
        val ms = Clock.System.now().toEpochMilliseconds()
        return Instant.fromEpochMilliseconds(ms).toLocalDateTime(TimeZone.currentSystemDefault()).date
    }

}

data class SalesScreenStateV2(
    val permissionsLoaded: Boolean = false,
    val canViewSales: Boolean = false,
    val isAdmin: Boolean = false,
    val total: Double = 0.0,
    val discounts: Double = 0.0,
    val sales: List<SaleApiResponse> = emptyList(),
    val selectedSale: SaleApiResponse? = null,
    val isLoading: Boolean = false,
    val loadFailure: RequestFailure? = null,
    val deleteFailure: RequestFailure? = null,
    val selectedDateStart: Long? = null,
    val selectedDateEnd: Long? = null,
    val periodFilter: SalesPeriodFilter = SalesPeriodFilter.Today,
)
