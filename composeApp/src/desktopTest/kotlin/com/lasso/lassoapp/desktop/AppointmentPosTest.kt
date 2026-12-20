package com.lasso.lassoapp.desktop

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.lasso.lassoapp.data.local.dao.SessionDao
import com.lasso.lassoapp.data.local.session.SessionRepository
import com.lasso.lassoapp.data.remote.LassoApi
import com.lasso.lassoapp.model.*
import com.lasso.lassoapp.model.room.Session
import com.lasso.lassoapp.screens.calendar.CalendarScreenViewModel
import com.lasso.lassoapp.screens.pos.PosViewModel
import com.lasso.lassoapp.screens.pos.v2.checkout_dialog.CheckoutDialogViewModelV2
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.HttpRequestPipeline
import org.junit.Test
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import java.lang.reflect.Proxy
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class AppointmentPosTest {
    @Test fun appointmentOpensPosWithServicesAndClientAndSubmitsThem() = runDesktopComposeUiTest(width = 1200, height = 900) {
        val session = Session(partnerId = 7, employeeId = 1, partnerName = "Salón", employeeName = "Ana",
            employeeRole = "administrador", token = "test-token")
        val repository = SessionRepository(object : SessionDao {
            override suspend fun insert(session: Session) = 1L
            override suspend fun deleteAll() = 1
            override suspend fun getSession() = session
            override suspend fun getSessions() = listOf(session)
        })
        val client = Client(4, "Mariana", partnerId = 7)
        val services = listOf(
            Service("Corte", id = 3, price = "250", commissionPercentage = null),
            Service("Manicure", id = 5, price = "100", commissionPercentage = null),
        )
        val sales = mutableListOf<Sale>()
        val api = Proxy.newProxyInstance(LassoApi::class.java.classLoader, arrayOf(LassoApi::class.java)) { proxy, method, args ->
            when (method.name) {
                "equals" -> proxy === args[0]
                "hashCode" -> System.identityHashCode(proxy)
                "getAppointmentCalendar" -> {
                    val start = args[0] as Long
                    AppointmentCalendarResponse(start, args[1] as Long, listOf(EmployeeAppointmentSchedule(1, "Ana", listOf(
                        CalendarAppointment(10, AppointmentClientSummary(client.id, client.name),
                            services.map { AppointmentServiceSummary(it.id!!, it.name) },
                            start + 10 * 3_600_000L, start + 11 * 3_600_000L),
                    ))))
                }
                "getClients" -> listOf(client)
                "getEmployees" -> listOf(Employee(1, "Ana", "ana@example.test", role = "administrador", partnerId = 7, updatedAt = null))
                "getServices" -> services
                "getProducts", "getProductCategories" -> emptyList<Any>()
                "registerSale" -> { sales.add(args[0] as Sale); Unit }
                else -> error("Unexpected API call: ${method.name}")
            }
        } as LassoApi
        // The startup billing notice needs a client; keep this calendar/POS test offline.
        val httpClient = HttpClient(OkHttp).apply {
            requestPipeline.intercept(HttpRequestPipeline.Before) { error("Offline test client") }
        }
        val app = koinApplication { modules(module {
            single { httpClient }
            single { repository }
            single<LassoApi> { api }
            factory { CalendarScreenViewModel(get(), get()) }
            factory { PosViewModel(get(), get()) }
            factory { CheckoutDialogViewModelV2(get(), get()) }
        }) }
        try {
            setContent {
                KoinIsolatedContext(app) {
                    CompositionLocalProvider(LocalDensity provides Density(1f)) {
                        Box(Modifier.requiredSize(1200.dp, 900.dp)) { DesktopApp() }
                    }
                }
            }
            waitUntil(timeoutMillis = 10_000) { onAllNodesWithText("Mariana").fetchSemanticsNodes().isNotEmpty() }
            onAllNodesWithText("Mariana")[0].performClick()
            onNodeWithText("Editar cita").assertIsDisplayed()
            waitUntil(timeoutMillis = 10_000) {
                onAllNodes(hasContentDescription("Cobrar cita") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
            }
            val cartButton = onNodeWithContentDescription("Cobrar cita").fetchSemanticsNode().boundsInRoot
            val deleteButton = onNodeWithContentDescription("Eliminar cita").fetchSemanticsNode().boundsInRoot
            kotlin.test.assertTrue(cartButton.right < deleteButton.left)
            onNodeWithContentDescription("Cobrar cita").performClick()
            onNodeWithContentDescription("Punto de Venta").assertIsSelected()
            onNodeWithText("Editar cita").assertDoesNotExist()
            onNodeWithText("Carrito (2)").assertIsDisplayed()
            onNodeWithText("Cobrar").performClick()
            onNodeWithText("Mariana").assertIsDisplayed()
            onNodeWithText("Efectivo").performClick()
            onNodeWithText("Confirmar pago en Efectivo").performClick()
            waitUntil(timeoutMillis = 10_000) { sales.isNotEmpty() }
            assertEquals(client.id, sales.single().clientId)
            assertEquals(setOf(3, 5), sales.single().saleDetails.map { it.itemId }.toSet())
            assertEquals(listOf(250.0, 100.0), sales.single().saleDetails.map { it.price })
            assertEquals(350.0, sales.single().payments.sumOf { it.total })
        } finally { app.close(); httpClient.close() }
    }
}
