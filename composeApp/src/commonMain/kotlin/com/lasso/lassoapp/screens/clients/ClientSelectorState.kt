package com.lasso.lassoapp.screens.clients

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lasso.lassoapp.data.remote.endpoints.ClientsApi
import com.lasso.lassoapp.model.Client
import com.lasso.lassoapp.model.ClientWriteRequest
import kotlinx.coroutines.CancellationException

internal class ClientSelectorState(private val api: ClientsApi) {
    var clients by mutableStateOf<List<Client>>(emptyList())
        private set
    var isLoading by mutableStateOf(false)
        private set
    var loadError by mutableStateOf<String?>(null)
        private set
    var isSaving by mutableStateOf(false)
        private set
    var saveError by mutableStateOf<String?>(null)
        private set

    suspend fun loadClients() {
        if (isLoading) return
        isLoading = true
        loadError = null
        try {
            clients = api.getClients().sortedBy(Client::name)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            loadError = error.message ?: "No se pudieron cargar los clientes."
        } finally {
            isLoading = false
        }
    }

    fun clearSaveError() { saveError = null }

    suspend fun createClient(request: ClientWriteRequest): Client? {
        if (isSaving) return null
        isSaving = true
        saveError = null
        return try {
            val client = api.registerClient(request)
            clients = (clients.filterNot { it.id == client.id } + client).sortedBy(Client::name)
            client
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            saveError = error.message ?: "No se pudo guardar el cliente."
            null
        } finally {
            isSaving = false
        }
    }
}
