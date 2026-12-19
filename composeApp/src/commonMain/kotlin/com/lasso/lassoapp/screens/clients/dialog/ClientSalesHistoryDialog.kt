package com.lasso.lassoapp.screens.clients.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lasso.lassoapp.model.ClientHistorySale
import com.lasso.lassoapp.model.SaleApiResponse
import com.lasso.lassoapp.screens.pos.v2.checkout_dialog.SalePaymentsDialog
import com.lasso.lassoapp.screens.sales.v2.SalesPeriodFilter
import com.lasso.lassoapp.screens.sales.v2.calculatePaymentBreakdown
import com.lasso.lassoapp.screens.sales.v2.custom_range.SalesCustomDateRangeDialog
import com.lasso.lassoapp.screens.sales.v2.empty_state.EmptySalesBody
import com.lasso.lassoapp.screens.sales.v2.localDateRange
import com.lasso.lassoapp.screens.sales.v2.payment_breakdown.SalesPaymentBreakdownRow
import com.lasso.lassoapp.screens.sales.v2.period_chips.PeriodChipsRow
import com.lasso.lassoapp.screens.sales.v2.summary.SalesSummaryCard
import com.lasso.lassoapp.screens.sales.v2.transaction_card.SalesTransactionCard
import com.lasso.lassoapp.screens.utils.LassoDialogFrame
import com.lasso.lassoapp.utils.parseCurrency
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

private val historySalesPeriods = listOf(null) + SalesPeriodFilter.entries

@Composable
internal fun ClientSalesHistoryDialog(
    sales: List<ClientHistorySale>,
    canViewSales: Boolean,
    onDismiss: () -> Unit,
    onSaleUpdated: (SaleApiResponse) -> Unit,
) {
    var period by remember { mutableStateOf<SalesPeriodFilter?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var customDates by remember { mutableStateOf<LongRange?>(null) }
    var paymentSaleId by remember { mutableStateOf<Int?>(null) }
    val timeZone = TimeZone.currentSystemDefault()
    val today = Clock.System.now().toLocalDateTime(timeZone).date
    val range = if (period == SalesPeriodFilter.Custom) {
        customDates?.let { dates ->
            Instant.fromEpochMilliseconds(dates.first).toLocalDateTime(TimeZone.UTC).date..
                Instant.fromEpochMilliseconds(dates.last).toLocalDateTime(TimeZone.UTC).date
        }
    } else {
        period?.localDateRange(today)
    }
    val visibleSales = remember(sales, range, timeZone, canViewSales) {
        if (!canViewSales) emptyList()
        else if (range == null) sales
        else sales.filter { sale ->
            sale.createdAt?.let { Instant.fromEpochMilliseconds(it).toLocalDateTime(timeZone).date in range } == true
        }
    }
    val paymentBreakdown = remember(visibleSales) {
        calculatePaymentBreakdown(visibleSales.asSequence().flatMap { it.payments.asSequence() })
    }

    LassoDialogFrame(
        onDismiss = onDismiss,
        expanded = canViewSales,
        color = MaterialTheme.colorScheme.background,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, top = 12.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Historial de ventas",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = "Cerrar historial de ventas")
            }
        }

        if (canViewSales) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(start = 20.dp, top = 8.dp, end = 20.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    SalesSummaryCard(
                        total = visibleSales.sumOf { it.netTotal.parseCurrency() },
                        discounts = visibleSales.sumOf { it.discountAmount.parseCurrency() },
                        transactionCount = visibleSales.size,
                    )
                }
                item { SalesPaymentBreakdownRow(paymentBreakdown) }
                item {
                    PeriodChipsRow(
                        selected = period,
                        onSelect = {
                            if (it == SalesPeriodFilter.Custom) showDatePicker = true
                            else period = it
                        },
                        periods = historySalesPeriods,
                        label = { it?.label ?: "Todas" },
                    )
                }
                if (visibleSales.isEmpty()) {
                    item { EmptySalesBody(Modifier.fillMaxWidth().padding(vertical = 20.dp)) }
                } else {
                    items(visibleSales, key = ClientHistorySale::id) { sale ->
                        SalesTransactionCard(sale, onRegisterPayment = { paymentSaleId = sale.id })
                    }
                }
            }
        } else {
            Text(
                "No tienes permiso para ver ventas.",
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (showDatePicker) {
        SalesCustomDateRangeDialog(
            onDismiss = { showDatePicker = false },
            onConfirm = { start, end ->
                if (start != null) {
                    customDates = start..(end ?: start)
                    period = SalesPeriodFilter.Custom
                }
                showDatePicker = false
            },
            initialStartMillis = customDates?.first,
            initialEndMillis = customDates?.last,
        )
    }
    paymentSaleId?.takeIf { canViewSales }?.let { saleId ->
        SalePaymentsDialog(
            saleId = saleId,
            onSaleUpdated = onSaleUpdated,
            onDismiss = { paymentSaleId = null },
        )
    }
}
