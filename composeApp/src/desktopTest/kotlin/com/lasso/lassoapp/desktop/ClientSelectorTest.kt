package com.lasso.lassoapp.desktop

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import com.lasso.lassoapp.data.remote.LassoApi
import com.lasso.lassoapp.model.Client
import com.lasso.lassoapp.model.ClientWriteRequest
import com.lasso.lassoapp.screens.clients.ClientSelectorField
import kotlinx.coroutines.CompletableDeferred
import org.junit.Test
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import java.lang.reflect.Proxy
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ClientSelectorTest {
    @Test fun dialogLoadsItsOwnClientsAndCreationCallsBackWithSavedClient() = runDesktopComposeUiTest {
        val client = Client(42, "Ana", partnerId = 1)
        val load = CompletableDeferred<List<Client>>()
        var loads = 0
        var saves = 0
        var callbacks = 0
        val unused = Proxy.newProxyInstance(LassoApi::class.java.classLoader, arrayOf(LassoApi::class.java)) { _, method, _ ->
            error("Unexpected API call: ${method.name}")
        } as LassoApi
        val api = object : LassoApi by unused {
            override suspend fun getClients(): List<Client> {
                loads++
                return load.await()
            }
            override suspend fun registerClient(request: ClientWriteRequest): Client {
                saves++
                return client.copy(id = 43, name = request.name)
            }
        }
        val selected = mutableStateOf<Client?>(null)
        val koin = koinApplication { modules(module { single<LassoApi> { api } }) }
        try {
            setContent {
                KoinIsolatedContext(koin) {
                    MaterialTheme {
                        Column {
                            ClientSelectorField(
                                selectedClient = selected.value,
                                enabled = true,
                                onClientSelected = { selected.value = it },
                                onClientCreated = { callbacks++; selected.value = it },
                                onClientRemoved = { selected.value = null },
                            )
                        }
                    }
                }
            }
            onNodeWithText("Buscar...").performClick()
            waitUntil { loads == 1 }
            onNodeWithText("Seleccionar cliente").assertIsDisplayed()
            onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)).assertIsDisplayed()
            onNodeWithText("Todavía no hay clientes registrados").assertDoesNotExist()
            runOnIdle { load.complete(listOf(client)) }
            waitUntil { onAllNodesWithText("Ana").fetchSemanticsNodes().isNotEmpty() }
            onNodeWithText("Ana").performClick()
            onNodeWithContentDescription("Quitar cliente").performClick()
            onNodeWithText("Nuevo").performClick()
            onAllNodes(hasSetTextAction())[0].performTextInput("María")
            onNodeWithText("Registrar").performClick()
            waitUntil { callbacks == 1 }
            onNodeWithText("María").assertIsDisplayed()
            assertEquals(43, selected.value?.id)
            assertEquals(1, saves)
            assertEquals(1, loads)
            onNodeWithText("Nuevo cliente").assertDoesNotExist()
        } finally {
            koin.close()
        }
    }
}
