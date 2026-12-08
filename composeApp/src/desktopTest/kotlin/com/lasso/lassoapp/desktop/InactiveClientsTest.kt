package com.lasso.lassoapp.desktop

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.Density
import com.lasso.lassoapp.data.remote.KtorLassoApi
import com.lasso.lassoapp.data.remote.LassoApi
import com.lasso.lassoapp.data.remote.LassoApiException
import com.lasso.lassoapp.model.Client
import com.lasso.lassoapp.model.ClientActivity
import com.lasso.lassoapp.model.ClientActivityItem
import com.lasso.lassoapp.model.Service
import com.lasso.lassoapp.screens.clients.inactive.*
import com.lasso.lassoapp.screens.configuration.ConfigurationScreenContent
import com.lasso.lassoapp.screens.configuration.ConfigurationScreenRoutes
import com.lasso.lassoapp.ui.theme.LightLassoColorScheme
import com.lasso.lassoapp.utils.buildWhatsAppUrl
import com.sun.net.httpserver.HttpServer
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpSend
import io.ktor.client.plugins.plugin
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.URLProtocol
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.serialization.json.Json
import org.junit.Test
import java.io.File
import java.lang.reflect.Proxy
import java.net.InetSocketAddress
import java.util.Collections
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.test.*

@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class InactiveClientsTest {
    private val manicure = Service("Manicure", id = 3, price = "250", commissionPercentage = null)

    @Test fun apiSendsBoundsAndOptionalServiceAndPropagatesErrors() = kotlinx.coroutines.runBlocking {
        val queries = Collections.synchronizedList(mutableListOf<String>())
        val reject = AtomicBoolean(false)
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/lasso/api/clients/inactive") { exchange ->
            assertEquals("GET", exchange.requestMethod)
            queries += exchange.requestURI.rawQuery
            val response = if (reject.get()) """{"error":"Servicio no encontrado"}"""
                else """[{"id":4,"partner_id":7,"name":"Ana García","phone":"5512345678","last_activity":{"type":"sale","id":45,"date":1793772000000,"items":[{"item_type":"product","item_id":3,"name":"Shampoo"},{"item_type":"service","item_id":8,"name":null}]}},{"id":5,"partner_id":7,"name":"Sin historial"}]"""
            val bytes = response.toByteArray(Charsets.UTF_8)
            exchange.responseHeaders.set("Content-Type", "application/json")
            exchange.sendResponseHeaders(if (reject.get()) 404 else 200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        val client = HttpClient(OkHttp) {
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
        client.plugin(HttpSend).intercept { request ->
            request.url.protocol = URLProtocol.HTTP
            request.url.host = "127.0.0.1"
            request.url.port = server.address.port
            execute(request)
        }
        try {
            val api = KtorLassoApi(client)
            val clients = api.getInactiveClients(100, 200)
            assertEquals("Ana García", clients.first().name)
            assertEquals(ClientActivity("sale", 45, 1793772000000, listOf(
                ClientActivityItem("product", 3, "Shampoo"), ClientActivityItem("service", 8, null),
            )), clients.first().lastActivity)
            assertNull(clients.last().lastActivity)
            assertEquals(setOf("startEpoch=100", "endEpoch=200"), queries.last().split('&').toSet())
            api.getInactiveClients(100, 200, 3)
            assertEquals(setOf("startEpoch=100", "endEpoch=200", "serviceId=3"), queries.last().split('&').toSet())
            reject.set(true)
            assertFailsWith<LassoApiException> { api.getInactiveClients(100, 200, 99) }
            Unit
        } finally { client.close(); server.stop(0) }
    }

    @Test fun changingFiltersCancelsOldLoadsAndFailureCanBeRetried() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val unused = Proxy.newProxyInstance(LassoApi::class.java.classLoader, arrayOf(LassoApi::class.java)) { _, method, _ ->
            error("Unexpected call: ${method.name}")
        } as LassoApi
        data class Request(val start: Long, val end: Long, val service: Int?, val response: CompletableDeferred<List<Client>>)
        val requests = mutableListOf<Request>()
        val api = object : LassoApi by unused {
            override suspend fun getServices() = listOf(manicure)
            override suspend fun getInactiveClients(startEpoch: Long, endEpoch: Long, serviceId: Int?): List<Client> {
                val request = Request(startEpoch, endEpoch, serviceId, CompletableDeferred())
                requests += request
                return request.response.await()
            }
        }
        val store = androidx.lifecycle.ViewModelStore()
        try {
            val model = InactiveClientsViewModel(api)
            store.put("inactive", model)
            runCurrent()
            assertTrue(model.state.value.isLoading)
            model.selectFilter(InactiveClientsFilter.Week)
            model.selectService(manicure)
            runCurrent()
            assertEquals(2, requests.size) // intermediate selection was canceled before dispatch.
            assertEquals(3, requests.last().service)
            assertTrue(requests.last().start < requests.last().end)
            val current = Client(2, "María", phone = "5512345678", partnerId = 7)
            requests.last().response.complete(listOf(current))
            requests.first().response.complete(listOf(current.copy(id = 1, name = "Old result")))
            runCurrent()
            assertEquals(listOf(current), model.state.value.clients)
            model.search("5512")
            assertEquals(listOf(current), model.state.value.filteredClients)
            model.reload(); runCurrent()
            requests.last().response.completeExceptionally(IllegalStateException("offline")); runCurrent()
            assertFalse(model.state.value.isLoading)
            assertNotNull(model.state.value.error)
            assertTrue(model.state.value.clients.isEmpty())
            model.applyCustomPeriod(InactivityPeriod(3, InactivityUnit.Weeks)); runCurrent()
            requests.last().response.complete(emptyList()); runCurrent()
            assertEquals(InactiveClientsFilter.Custom, model.state.value.filter)
            assertNull(model.state.value.error)
            model.selectService(null); runCurrent()
            assertNull(requests.last().service)
        } finally { store.clear(); Dispatchers.resetMain() }
    }

    @Test fun screenSupportsServiceCustomPeriodAndWhatsAppGreeting() = runDesktopComposeUiTest(width = 430, height = 932) {
        val activityDate = LocalDate(2026, 11, 4).atStartOfDayIn(TimeZone.currentSystemDefault()).toEpochMilliseconds()
        val client = Client(1, "Ana García", phone = "5512345678", partnerId = 7,
            lastActivity = ClientActivity("sale", 45, activityDate, listOf(
                ClientActivityItem("service", 3, "Manicure"),
                ClientActivityItem("product", 4, "Shampoo"),
                ClientActivityItem("product", 5, null),
            )))
        val state = mutableStateOf(InactiveClientsState(clients = listOf(client), services = listOf(manicure),
            isLoading = false, servicesLoading = false))
        var openedUrl: String? = null
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f), LocalUriHandler provides object : UriHandler {
                override fun openUri(uri: String) { openedUrl = uri }
            }) {
                MaterialTheme(colorScheme = LightLassoColorScheme) {
                    InactiveClientsScreenContent(state.value,
                        onServiceSelected = { state.value = state.value.copy(selectedService = it) },
                        onFilterSelected = { state.value = state.value.copy(filter = it) },
                        onCustomPeriod = { state.value = state.value.copy(filter = InactiveClientsFilter.Custom, customPeriod = it) },
                        onSearch = { state.value = state.value.copy(searchQuery = it) },
                        onRetry = {}, onRetryServices = {})
                }
            }
        }
        onNodeWithText("Clientes inactivos").assertIsDisplayed()
        onNodeWithText("Buscar...").performTextInput("Sin coincidencias")
        onNodeWithText("No encontramos clientes con esa búsqueda.").assertIsDisplayed()
        onNode(hasSetTextAction()).performTextClearance()
        onNodeWithText("Ana García").assertIsDisplayed()
        onNodeWithContentDescription("Abrir WhatsApp con Ana García").performScrollTo().performClick()
        assertEquals(buildWhatsAppUrl(client.phone!!, "hola Ana García"), openedUrl)
        onNodeWithText("Última compra · 4 de noviembre de 2026").performScrollTo().assertIsDisplayed()
        onNodeWithText("Servicio: Manicure").assertIsDisplayed()
        onNodeWithText("Producto: Shampoo").assertIsDisplayed()
        onNodeWithText("Producto: Nombre no disponible").assertIsDisplayed()
        saveScreenshot("screen")
        state.value = state.value.copy(clients = listOf(client.copy(
            lastActivity = ClientActivity("appointment", 46, activityDate, emptyList()),
        )))
        onNodeWithText("Última cita · 4 de noviembre de 2026").performScrollTo().assertIsDisplayed()
        onNodeWithText("Sin detalle de servicios o productos").assertIsDisplayed()
        state.value = state.value.copy(clients = listOf(client.copy(lastActivity = null)))
        onNodeWithText("Sin detalle de servicios o productos").assertDoesNotExist()
        onNodeWithText("Cualquiera").performScrollTo().performClick()
        onNodeWithText("Manicure").performClick()
        onNodeWithText("Cambiar servicio...").assertDoesNotExist()
        onNodeWithText("Cualquiera").assertDoesNotExist()
        onNodeWithContentDescription("Quitar Manicure").assertIsDisplayed().performClick()
        onNodeWithText("Cualquiera").assertIsDisplayed()
        onNodeWithText("Personalizado").performScrollTo().performClick()
        onNodeWithText("Período personalizado").assertIsDisplayed()
        onNodeWithText("3").performTextReplacement("0")
        onNodeWithText("Aplicar").assertIsNotEnabled()
        onNodeWithText("0").performTextReplacement("3")
        onNodeWithText("Meses").performClick()
        onNodeWithText("Semanas").performClick()
        saveScreenshot("custom-dialog")
        onNodeWithText("Aplicar").performClick()
        onNodeWithText("Sin citas ni compras durante 3 semanas.").assertIsDisplayed()
        onNodeWithText("Período personalizado").assertDoesNotExist()
    }

    @Test fun moreScreenTileOpensInactiveClients() = runDesktopComposeUiTest(width = 430, height = 932) {
        var destination: ConfigurationScreenRoutes? = null
        setContent { MaterialTheme { ConfigurationScreenContent({}, { destination = it }, isAdmin = true) } }
        saveScreenshot("more-screen")
        onNodeWithText("Clientes inactivos").performScrollTo().performClick()
        assertEquals(ConfigurationScreenRoutes.INACTIVE_CLIENTS, destination)
    }

    private fun ComposeUiTest.saveScreenshot(name: String) {
        val roots = onAllNodes(isRoot())
        val bitmap = roots[roots.fetchSemanticsNodes().lastIndex].captureToImage().asSkiaBitmap()
        val directory = File("build/inactive-clients-screenshots").apply { mkdirs() }
        org.jetbrains.skia.Image.makeFromBitmap(bitmap).encodeToData()?.use {
            File(directory, "$name.png").writeBytes(it.bytes)
        }
    }
}
