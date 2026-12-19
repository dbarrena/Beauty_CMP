package com.lasso.lassoapp

import com.lasso.lassoapp.data.remote.endpoints.ClientsApi
import com.lasso.lassoapp.model.Client
import com.lasso.lassoapp.model.ClientDetails
import com.lasso.lassoapp.model.ClientWriteRequest
import com.lasso.lassoapp.screens.clients.ClientSelectorState
import kotlin.test.*
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ClientSelectorStateTest {
    private class FakeApi : ClientsApi {
        override suspend fun getClientDetails(id: Int): ClientDetails = error("Unused")
        override suspend fun getInactiveClients(startEpoch: Long, endEpoch: Long, serviceId: Int?): List<Client> = error("Unused")
        val client = Client(42, "Ana", partnerId = 1)
        var loadGate = CompletableDeferred<List<Client>>()
        var saveGate = CompletableDeferred<Client>()
        var loads = 0
        var saves = 0
        override suspend fun getClients(): List<Client> {
            loads++
            return loadGate.await()
        }
        override suspend fun registerClient(request: ClientWriteRequest): Client {
            saves++
            return saveGate.await()
        }
        override suspend fun editClient(id: Int, request: ClientWriteRequest): Client = error("Unused")
        override suspend fun disableClient(id: Int): Unit = error("Unused")
    }

    @Test fun loadingStaysActiveUntilResponseAndFailuresCanBeRetried() = runTest {
        val api = FakeApi()
        val selector = ClientSelectorState(api)
        launch { selector.loadClients() }
        runCurrent()
        assertTrue(selector.isLoading)
        selector.loadClients()
        assertEquals(1, api.loads)
        api.loadGate.completeExceptionally(IllegalStateException("Load failed"))
        runCurrent()
        assertFalse(selector.isLoading)
        assertEquals("Load failed", selector.loadError)
        api.loadGate = CompletableDeferred(listOf(api.client))
        selector.loadClients()
        assertNull(selector.loadError)
        assertEquals(listOf(api.client), selector.clients)
    }

    @Test fun creationReturnsSavedClientAndPreventsDuplicateRequests() = runTest {
        val api = FakeApi()
        val selector = ClientSelectorState(api)
        val request = ClientWriteRequest(name = "Ana")
        var created: Client? = null
        launch { created = selector.createClient(request) }
        runCurrent()
        assertTrue(selector.isSaving)
        assertNull(selector.createClient(request))
        assertEquals(1, api.saves)
        api.saveGate.completeExceptionally(IllegalStateException("Save failed"))
        runCurrent()
        assertNull(created)
        assertFalse(selector.isSaving)
        assertEquals("Save failed", selector.saveError)
        api.saveGate = CompletableDeferred(api.client)
        assertEquals(api.client, selector.createClient(request))
        assertNull(selector.saveError)
        assertEquals(listOf(api.client), selector.clients)
    }

    @Test fun cancellingRequestsClearsLoadingAndSavingWithoutErrors() = runTest {
        val selector = ClientSelectorState(FakeApi())
        val load = launch { selector.loadClients() }
        val save = launch { selector.createClient(ClientWriteRequest(name = "Ana")) }
        runCurrent()
        load.cancel()
        save.cancel()
        runCurrent()
        assertFalse(selector.isLoading)
        assertFalse(selector.isSaving)
        assertNull(selector.loadError)
        assertNull(selector.saveError)
    }
}
