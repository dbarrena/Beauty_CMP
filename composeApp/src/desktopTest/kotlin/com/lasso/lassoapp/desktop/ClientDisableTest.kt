package com.lasso.lassoapp.desktop

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.*
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.lasso.lassoapp.data.remote.LassoApi
import com.lasso.lassoapp.data.remote.LassoApiException
import com.lasso.lassoapp.model.Client
import com.lasso.lassoapp.screens.clients.ClientsScreen
import com.lasso.lassoapp.screens.clients.ClientsViewModel
import org.junit.Test
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import java.lang.reflect.Proxy
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ClientDisableTest {
    @Test
    fun confirmsBeforeDisablingAndKeepsClientForRetryOnFailure() = runDesktopComposeUiTest(width = 1024, height = 1000) {
        val client = Client(42, "Ana García", partnerId = 7)
        val attempts = mutableListOf<Int>()
        val unused = Proxy.newProxyInstance(LassoApi::class.java.classLoader, arrayOf(LassoApi::class.java)) { _, method, _ ->
            error("Unexpected API call: ${method.name}")
        } as LassoApi
        val api = object : LassoApi by unused {
            override suspend fun getClientDirectory() = listOf(client)
            override suspend fun disableClient(id: Int) {
                attempts += id
                if (attempts.size == 1) throw LassoApiException("No se pudo desactivar el cliente", 500)
            }
        }
        val owner = object : ViewModelStoreOwner { override val viewModelStore = ViewModelStore() }
        val app = koinApplication { modules(module { factory { ClientsViewModel(api) } }) }
        try {
            setContent {
                KoinIsolatedContext(app) {
                    CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                        MaterialTheme { ClientsScreen() }
                    }
                }
            }
            onNodeWithContentDescription("Editar cliente").performClick()
            val disable = onNodeWithContentDescription("Desactivar cliente")
            disable.performScrollTo().performClick()
            onNodeWithText("¿Quieres desactivar a Ana García? Se conservarán sus citas y ventas.").assertIsDisplayed()
            onNodeWithContentDescription("Close").performClick()
            runOnIdle { assertEquals(emptyList(), attempts) }

            disable.performClick()
            onNodeWithText("Desactivar").performClick()
            onNodeWithText("No se pudo desactivar el cliente").assertExists()
            disable.performScrollTo().performClick()
            onNodeWithText("Desactivar").performClick()

            onNodeWithText("Editar cliente").assertDoesNotExist()
            onNodeWithText(client.name).assertDoesNotExist()
            onNodeWithText("Todavía no hay clientes registrados").assertIsDisplayed()
            runOnIdle { assertEquals(listOf(42, 42), attempts) }
        } finally {
            owner.viewModelStore.clear()
            app.close()
        }
    }
}
