package com.lasso.lassoapp.screens.cash_closure.records

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lasso.lassoapp.data.remote.LassoApi
import com.lasso.lassoapp.model.CashClosureRecordsResponse
import com.lasso.lassoapp.screens.utils.toLocalDateTimeString
import com.lasso.lassoapp.screens.utils.RequestFailure
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CashClosureRecordsScreenViewModel(private val lassoApi: LassoApi): ViewModel() {
    private val _state = MutableStateFlow(CashClosureRecordsScreenState())
    val state: StateFlow<CashClosureRecordsScreenState> = _state.asStateFlow()

    init {
        getCashClosureRecords()
    }

    fun getCashClosureRecords() {
        if (_state.value.isLoading) return
        _state.value = _state.value.copy(isLoading = true, loadFailure = null)

        viewModelScope.launch {
            try {
                val cashClosures = lassoApi.getCashClosureRecords()
                    .sortedByDescending { it.id }
                    .map { it.copy(formattedDate = it.closedAt.toLocalDateTimeString()) }
                _state.value = _state.value.copy(cashClosures = cashClosures)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _state.value = _state.value.copy(loadFailure = RequestFailure("No se pudieron cargar los cortes de caja."))
            } finally {
                _state.value = _state.value.copy(isLoading = false)
            }
        }
    }

    fun setSelectedCashClosure(cashClosureRecordsResponse: CashClosureRecordsResponse) {
        _state.value = _state.value.copy(selectedCashClosure = cashClosureRecordsResponse)
    }
}

data class CashClosureRecordsScreenState(
    val cashClosures: List<CashClosureRecordsResponse> = emptyList(),
    val selectedCashClosure: CashClosureRecordsResponse? = null,
    val isLoading: Boolean = false,
    val loadFailure: RequestFailure? = null,
    val selectedDateStart: Long? = null,
    val selectedDateEnd: Long? = null
)
