package com.lasso.lassoapp.screens.pos.v2.checkout_dialog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lasso.lassoapp.data.remote.LassoApi
import com.lasso.lassoapp.model.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

internal interface SalePaymentsRepository {
    suspend fun load(id: Int): SaleApiResponse?
    suspend fun add(id: Int, payments: List<Payment>): SaleApiResponse
}

class SalePaymentsViewModel internal constructor(private val repository: SalePaymentsRepository) : ViewModel() {
    constructor(api: LassoApi) : this(object : SalePaymentsRepository {
        override suspend fun load(id: Int) = api.getSale(id)
        override suspend fun add(id: Int, payments: List<Payment>) =
            api.addSalePayments(id, SalePaymentsAddApiRequest(payments))
    })

    data class State(
        val sale: SaleApiResponse? = null,
        val isLoading: Boolean = true,
        val isSubmitting: Boolean = false,
        val error: String? = null,
        val step: CheckoutStep = CheckoutStep.MethodPicker,
        val draftPayments: List<CheckoutPayment> = emptyList(),
    )

    private val _state = MutableStateFlow(State())
    val state = _state.asStateFlow()
    private var loadJob: Job? = null

    fun load(id: Int) {
        if (_state.value.isSubmitting) return
        loadJob?.cancel()
        _state.value = State()
        loadJob = viewModelScope.launch {
            try {
                val sale = repository.load(id) ?: error("No se pudo cargar la venta. Intenta de nuevo.")
                _state.value = State(sale = sale, isLoading = false)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _state.value = State(isLoading = false, error = error.message ?: "No se pudo cargar la venta.")
            }
        }
    }

    fun selectMethod(method: CheckoutPaymentMethod) {
        if (_state.value.isLoading || (_state.value.sale?.pendingAmount ?: 0.0) <= 0) return
        _state.update { it.copy(step = CheckoutStep.SplitPayment(method), draftPayments = emptyList()) }
    }

    fun back() {
        if (!_state.value.isLoading) _state.update { it.copy(step = CheckoutStep.MethodPicker, draftPayments = emptyList()) }
    }

    fun submit(payments: List<CheckoutPayment>) {
        val current = _state.value
        val sale = current.sale ?: return
        if (current.isLoading || current.step is CheckoutStep.Success) return
        val snapshot = payments.map { it.copy() }
        if (snapshot.isEmpty() || snapshot.any { !it.total.isFinite() || it.total <= 0 || it.total > sale.pendingAmount }) return
        val cents = snapshot.sumOf { (it.total * 100).roundToLong() }
        if (cents <= 0 || cents > (sale.pendingAmount * 100).roundToLong()) {
            _state.update { it.copy(error = "Los pagos exceden el saldo pendiente de la venta.") }
            return
        }
        _state.update { it.copy(isLoading = true, isSubmitting = true, error = null, draftPayments = snapshot) }
        viewModelScope.launch {
            try {
                val updated = repository.add(sale.id, snapshot.map { Payment(it.total, it.paymentType.key) })
                _state.update {
                    it.copy(sale = updated, isLoading = false, isSubmitting = false,
                        step = CheckoutStep.Success(cents / 100.0), draftPayments = emptyList())
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                // An ambiguous network failure may have committed. Reload before offering another payment.
                val refreshed = try {
                    repository.load(sale.id)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) { null }
                _state.value = State(
                    sale = refreshed, isLoading = false,
                    error = "No se pudo confirmar el pago. Revisa los pagos registrados antes de intentar de nuevo." +
                        (error.message?.let { " $it" } ?: ""),
                )
            }
        }
    }
}
