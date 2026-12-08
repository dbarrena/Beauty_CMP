package com.lasso.lassoapp.screens.clients.inactive

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lasso.lassoapp.data.remote.LassoApi
import com.lasso.lassoapp.model.Client
import com.lasso.lassoapp.model.Service
import com.lasso.lassoapp.screens.clients.filterClients
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

data class InactiveClientsState(
    val clients: List<Client> = emptyList(),
    val searchQuery: String = "",
    val services: List<Service> = emptyList(),
    val selectedService: Service? = null,
    val filter: InactiveClientsFilter = InactiveClientsFilter.Month,
    val customPeriod: InactivityPeriod = InactivityPeriod(3, InactivityUnit.Months),
    val isLoading: Boolean = true,
    val servicesLoading: Boolean = true,
    val error: String? = null,
    val servicesError: String? = null,
) {
    val period: InactivityPeriod get() = filter.period ?: customPeriod
    val filteredClients: List<Client> get() = filterClients(clients, searchQuery)
}

class InactiveClientsViewModel(private val api: LassoApi) : ViewModel() {
    private val _state = MutableStateFlow(InactiveClientsState())
    val state = _state.asStateFlow()
    private var loadJob: Job? = null

    init {
        loadServices()
        reload()
    }

    fun loadServices() {
        viewModelScope.launch {
            _state.value = _state.value.copy(servicesLoading = true, servicesError = null)
            try {
                val services = api.getServices().filter { (it.id ?: 0) > 0 }.sortedBy { it.name }
                _state.value = _state.value.copy(services = services, servicesLoading = false)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _state.value = _state.value.copy(servicesLoading = false, servicesError = "No se pudieron cargar los servicios")
            }
        }
    }

    fun selectService(service: Service?) {
        if (service != null && (service.id ?: 0) <= 0) return
        _state.value = _state.value.copy(selectedService = service)
        reload()
    }

    fun selectFilter(filter: InactiveClientsFilter) {
        if (filter == InactiveClientsFilter.Custom) return // Applied only after confirming the dialog.
        _state.value = _state.value.copy(filter = filter)
        reload()
    }

    fun applyCustomPeriod(period: InactivityPeriod) {
        if (inactivityRange(period, Clock.System.now(), TimeZone.currentSystemDefault()) == null) return
        _state.value = _state.value.copy(filter = InactiveClientsFilter.Custom, customPeriod = period)
        reload()
    }

    fun search(query: String) {
        _state.value = _state.value.copy(searchQuery = query)
    }

    fun reload() {
        loadJob?.cancel()
        val selection = _state.value
        val range = inactivityRange(selection.period, Clock.System.now(), TimeZone.currentSystemDefault()) ?: return
        _state.value = _state.value.copy(isLoading = true, error = null, clients = emptyList())
        loadJob = viewModelScope.launch {
            try {
                val clients = api.getInactiveClients(range.startEpoch, range.endEpoch, selection.selectedService?.id)
                // A superseded request must never replace results for the current filters.
                coroutineContext.ensureActive()
                _state.value = _state.value.copy(clients = clients, isLoading = false)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                coroutineContext.ensureActive()
                _state.value = _state.value.copy(isLoading = false, error = "No se pudieron cargar los clientes inactivos")
            }
        }
    }
}
