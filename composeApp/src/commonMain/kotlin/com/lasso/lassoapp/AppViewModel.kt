package com.lasso.lassoapp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lasso.lassoapp.data.local.session.SessionRepository
import com.lasso.lassoapp.data.remote.endpoints.EmployeesApi
import com.lasso.lassoapp.model.room.Session
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AppViewModel(
    private val sessionRepository: SessionRepository,
    private val employeesApi: EmployeesApi,
) : ViewModel() {
    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            sessionRepository.sessionChanges.collect { loadSession() }
        }
        viewModelScope.launch { sessionRepository.refreshPermissions(employeesApi) }
    }

    private suspend fun loadSession() {
        val session = sessionRepository.getSession()?.takeIf { it.token.isNotBlank() }
        _state.value = AppState(isLoggedIn = session != null, isAdmin = session?.isAdmin == true, session = session)
    }

    fun setLoggedIn() {
        viewModelScope.launch { loadSession() }
    }

    fun setLoggedOut() {
        _state.value = AppState(isLoggedIn = false)
    }
}

data class AppState(
    val isLoggedIn: Boolean? = null,
    val isAdmin: Boolean = false,
    val session: Session? = null,
)
