package com.lasso.lassoapp.screens.sales.v2

import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.lasso.lassoapp.screens.utils.RequestFailureOverlay
import org.koin.compose.viewmodel.koinViewModel

/**
 * Figma-aligned sales history UI (summary, payment breakdown, period chips, rich cards).
 */
@Composable
fun SalesScreenV2(
    onBack: () -> Unit = {},
) {
    val viewModel = koinViewModel<SalesScreenViewModelV2>()
    val state by viewModel.state.collectAsState()

    if (!state.permissionsLoaded) {
        LinearProgressIndicator()
        return
    }
    if (!state.canViewSales) {
        Text("No tienes permiso para ver ventas.")
        return
    }

    RequestFailureOverlay(
        state.deleteFailure ?: state.loadFailure,
        onRetry = if (state.deleteFailure == null) viewModel::reloadSales else null,
    ) {
        SalesScreenContentV2(
            state = state,
            isAdmin = state.isAdmin,
            onBack = onBack,
            onReloadSales = viewModel::reloadSales,
            onClearSelectedSale = viewModel::clearSelectedSale,
            onLoadForPeriod = viewModel::loadForPeriod,
            onApplyCustomDateRange = viewModel::applyCustomDateRange,
            onSetSelectedSale = viewModel::setSelectedSale,
            onDeleteSale = viewModel::deleteSale,
            onSalePaymentsUpdated = viewModel::onSalePaymentsUpdated,
        )
    }
}
