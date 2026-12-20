package com.lasso.lassoapp.screens.clients.dialog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.Icons
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lasso.lassoapp.data.remote.LassoApi
import com.lasso.lassoapp.model.ClientDetails
import com.lasso.lassoapp.model.SaleApiResponse
import com.lasso.lassoapp.model.SavedAppointment
import com.lasso.lassoapp.model.withUpdatedPayments
import com.lasso.lassoapp.screens.configuration.ConfigurationTile
import com.lasso.lassoapp.screens.utils.rememberLoadingShimmer
import com.lasso.lassoapp.ui.theme.LassoOutlineHairline
import com.lasso.lassoapp.ui.theme.LassoPrimary
import com.lasso.lassoapp.ui.theme.LassoSecondary
import com.lasso.lassoapp.ui.theme.LassoTextMuted
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import org.koin.compose.koinInject

@Composable
internal fun ClientHistoryCards(
    clientId: Int,
    onAppointmentChanged: (Int, SavedAppointment?) -> Unit,
    onSalePaymentsUpdated: (SaleApiResponse) -> Unit,
) {
    val api = koinInject<LassoApi>()
    var details by remember(clientId, api) { mutableStateOf<Result<ClientDetails>?>(null) }
    var showAppointments by remember(clientId) { mutableStateOf(false) }
    var showSales by remember(clientId) { mutableStateOf(false) }
    LaunchedEffect(clientId, api) {
        details = try {
            Result.success(api.getClientDetails(clientId))
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            Result.failure(exception)
        }
    }

    val loadingBrush = if (details == null) rememberLoadingShimmer() else null
    val border = BorderStroke(1.dp, LassoOutlineHairline)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ConfigurationTile(
            title = "Historial de citas",
            subtitle = "Administra las citas de este cliente",
            icon = Icons.Default.CalendarMonth,
            containerColor = LassoPrimary.copy(alpha = 0.1f),
            iconTint = LassoPrimary,
            onClick = { if (details?.isSuccess == true) showAppointments = true },
            border = border,
            loadingBrush = loadingBrush,
        )
        ConfigurationTile(
            title = "Historial de ventas",
            subtitle = "Administra las ventas de este cliente",
            icon = Icons.Default.ShoppingCart,
            containerColor = LassoSecondary.copy(alpha = 0.1f),
            iconTint = LassoSecondary,
            onClick = { if (details?.isSuccess == true) showSales = true },
            border = border,
            loadingBrush = loadingBrush,
        )
        if (details?.isFailure == true) {
            Text(
                "No se pudo cargar el historial del cliente",
                style = MaterialTheme.typography.bodySmall,
                color = LassoTextMuted,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }

    fun updateSale(sale: SaleApiResponse) {
        val current = details?.getOrNull() ?: return
        if (sale.partnerId != current.client.partnerId) return
        val sales = current.sales.mapNotNull { cached ->
            when {
                cached.id != sale.id -> cached
                sale.clientId == clientId -> cached.withUpdatedPayments(sale)
                else -> null
            }
        }
        details = Result.success(current.copy(sales = sales))
        onSalePaymentsUpdated(sale)
    }

    val loadedDetails = details?.getOrNull()
    if (showAppointments && loadedDetails != null) {
        fun updateHistory(id: Int, updated: SavedAppointment? = null) {
            val current = details?.getOrNull() ?: return
            val remaining = current.appointments.filterNot { it.id == id }
            val appointments = if (updated?.clientId == clientId &&
                updated.endsAt <= Clock.System.now().toEpochMilliseconds()
            ) {
                (remaining + updated).sortedWith(compareByDescending(SavedAppointment::startsAt).thenByDescending(SavedAppointment::id))
            } else {
                remaining
            }
            details = Result.success(current.copy(appointments = appointments))
            onAppointmentChanged(id, updated)
        }

        ClientAppointmentHistoryDialog(
            client = loadedDetails.client,
            appointments = loadedDetails.appointments,
            api = api,
            onDismiss = { showAppointments = false },
            onUpdated = { updateHistory(it.id, it) },
            onDeleted = { updateHistory(it) },
            onSalePaymentsUpdated = ::updateSale,
        )
    }
    if (showSales && loadedDetails != null) {
        ClientSalesHistoryDialog(
            sales = loadedDetails.sales,
            canViewSales = loadedDetails.canViewSales,
            onDismiss = { showSales = false },
            onSaleUpdated = ::updateSale,
        )
    }
}
