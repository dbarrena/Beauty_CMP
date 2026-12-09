package com.lasso.lassoapp.screens.pos.v2.checkout_dialog

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.lasso.lassoapp.model.*
import com.lasso.lassoapp.screens.pos.v2.checkout_dialog.payment_amount.CheckoutSplitPaymentContent
import com.lasso.lassoapp.screens.pos.v2.checkout_dialog.payment_method.CheckoutPaymentMethodPickerContent
import com.lasso.lassoapp.screens.pos.v2.checkout_dialog.payment_method.CheckoutPaymentLoadingContent
import com.lasso.lassoapp.screens.pos.v2.checkout_dialog.success.CheckoutSaleSuccessContent
import com.lasso.lassoapp.screens.utils.LassoDialogFrame
import org.koin.compose.viewmodel.koinViewModel

/** Existing-sale checkout is isolated from the new-sale cart and its checkout state. */
@Composable
fun SalePaymentsDialog(saleId: Int, onSaleUpdated: (SaleApiResponse) -> Unit, onDismiss: () -> Unit) {
    val viewModel = koinViewModel<SalePaymentsViewModel>(key = "sale-payments-$saleId")
    val state by viewModel.state.collectAsState()
    val latestOnUpdated by rememberUpdatedState(onSaleUpdated)
    LaunchedEffect(saleId) { viewModel.load(saleId) }
    LaunchedEffect(state.sale) { state.sale?.let { latestOnUpdated(it) } }
    val close = { if (!state.isSubmitting) onDismiss() }
    val title = "Agregar pago"

    LassoDialogFrame(onDismiss = close) {
        CheckoutHeaderTransition(showBack = state.step is CheckoutStep.SplitPayment) {
            val sale = state.sale
            when {
                state.isLoading && !state.isSubmitting -> CheckoutPaymentLoadingContent(title, close)
                sale == null -> CheckoutDialogLayout(
                    onClose = close,
                    header = { Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold) },
                ) {
                    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    TextButton(onClick = { viewModel.load(saleId) }) { Text("Reintentar") }
                }
                state.step is CheckoutStep.Success -> CheckoutSaleSuccessContent(
                    collectedAmount = (state.step as CheckoutStep.Success).collectedAmount,
                    title = "¡Pago registrado!",
                    onClose = close,
                )
                sale.pendingAmount <= 0 -> CheckoutDialogLayout(
                    onClose = close,
                    header = { Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold) },
                ) {
                    Text("Esta venta ya está pagada.")
                    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
                state.step is CheckoutStep.SplitPayment -> CheckoutSplitPaymentContent(
                    totalPrice = sale.pendingAmount,
                    checkoutPaymentMethod = (state.step as CheckoutStep.SplitPayment).checkoutPaymentMethod,
                    title = title,
                    state = CheckoutDialogViewModelV2.CheckoutDialogState(
                        isLoading = state.isLoading, isSubmitting = state.isSubmitting, error = state.error,
                    ),
                    initialPayments = state.draftPayments,
                    requirePositivePayment = true,
                    showEmployeeSelector = false,
                    onBack = viewModel::back,
                    onClose = close,
                    onSelectEmployee = {},
                    onRegisterSale = viewModel::submit,
                )
                else -> CheckoutPaymentMethodPickerContent(
                    totalPrice = sale.pendingAmount,
                    title = title,
                    showDiscountAction = false,
                    onClose = close,
                    onMethodClicked = viewModel::selectMethod,
                    onRegisterDiscountClicked = {},
                    clientSelector = state.error?.let { message ->
                        { Text(message, color = MaterialTheme.colorScheme.error, fontSize = 14.sp) }
                    },
                )
            }
        }
    }
}
