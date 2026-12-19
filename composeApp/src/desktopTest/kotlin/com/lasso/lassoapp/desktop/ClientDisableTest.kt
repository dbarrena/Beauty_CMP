package com.lasso.lassoapp.desktop

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.*
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.lasso.lassoapp.data.local.dao.SessionDao
import com.lasso.lassoapp.data.local.session.SessionRepository
import com.lasso.lassoapp.data.remote.LassoApi
import com.lasso.lassoapp.data.remote.LassoApiException
import com.lasso.lassoapp.model.AppointmentPartySummary
import com.lasso.lassoapp.model.AppointmentServiceSummary
import com.lasso.lassoapp.model.AppointmentWriteRequest
import com.lasso.lassoapp.model.Client
import com.lasso.lassoapp.model.ClientDetails
import com.lasso.lassoapp.model.ClientHistorySale
import com.lasso.lassoapp.model.ClientHistorySaleItem
import com.lasso.lassoapp.model.Employee
import com.lasso.lassoapp.model.MessageResponse
import com.lasso.lassoapp.model.Payment
import com.lasso.lassoapp.model.PaymentApiResponse
import com.lasso.lassoapp.model.SaleApiResponse
import com.lasso.lassoapp.model.SalePaymentsAddApiRequest
import com.lasso.lassoapp.model.SavedAppointment
import com.lasso.lassoapp.model.Service
import com.lasso.lassoapp.model.room.Session
import com.lasso.lassoapp.screens.clients.ClientsScreen
import com.lasso.lassoapp.screens.clients.ClientsViewModel
import com.lasso.lassoapp.screens.clients.dialog.ClientSalesHistoryDialog
import com.lasso.lassoapp.screens.pos.v2.checkout_dialog.SalePaymentsViewModel
import com.lasso.lassoapp.screens.utils.toEpochMillis
import com.lasso.lassoapp.utils.formatCurrency
import kotlinx.coroutines.CompletableDeferred
import kotlinx.datetime.LocalDateTime
import org.junit.Test
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import java.lang.reflect.Proxy
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ClientDisableTest {
    @Test
    fun confirmsBeforeDisablingAndKeepsClientForRetryOnFailure() = runDesktopComposeUiTest(width = 1024, height = 640) {
        val client = Client(42, "Ana García", partnerId = 7)
        val employee = Employee(5, "Elena", "elena@example.com", role = "administrador", partnerId = 7, updatedAt = null)
        val session = Session(
            partnerId = 7, employeeId = employee.id, partnerName = "Studio",
            employeeName = employee.name, employeeRole = employee.role, token = "test-token",
        )
        val dao = object : SessionDao {
            override suspend fun insert(session: Session): Long = error("Unexpected insert")
            override suspend fun deleteAll(): Int = error("Unexpected delete")
            override suspend fun getSession() = session
            override suspend fun getSessions() = listOf(session)
        }
        val appointment = SavedAppointment(
            id = 11, partnerId = 7, employeeId = employee.id, clientId = client.id,
            startsAt = LocalDateTime(2024, 1, 1, 10, 0).toEpochMillis(),
            endsAt = LocalDateTime(2024, 1, 1, 11, 0).toEpochMillis(),
            services = listOf(AppointmentServiceSummary(3, "Manicure")),
            notes = "Usar el esmalte rojo",
            employees = AppointmentPartySummary(employee.id, employee.name),
        )
        val manicure = Service("Manicure", id = 3, price = "140", commissionPercentage = null)
        val sale = ClientHistorySale(
            id = 31,
            clientId = client.id,
            clientName = client.name,
            partnerId = client.partnerId,
            createdAt = appointment.startsAt,
            total = "$140.00",
            discountAmount = "$10.00",
            netTotal = "$130.00",
            paidTotal = "$80.00",
            balanceDue = "$50.00",
            isPaid = false,
            hasPendingPayments = true,
            saleDetails = listOf(ClientHistorySaleItem(1, 31, "service", 3, 1, "$140.00", service = manicure)),
            payments = listOf(PaymentApiResponse(total = "$80.00", paymentType = "cash")),
        )
        var checkoutSale = SaleApiResponse(
            id = sale.id, total = sale.total, discountAmount = sale.discountAmount,
            clientId = client.id, clientName = client.name, partnerId = client.partnerId,
            createdAt = appointment.startsAt, updatedAt = null, saleDetails = emptyList(),
            payments = sale.payments, netTotal = sale.netTotal, paidTotal = sale.paidTotal,
            balanceDue = sale.balanceDue, isPaid = false,
        )
        val salePayments = mutableListOf<List<Payment>>()
        val details = CompletableDeferred<ClientDetails>()
        val detailsRequests = mutableListOf<Int>()
        val deletedAppointments = mutableListOf<Int>()
        val appointmentEdits = mutableListOf<Pair<Int, AppointmentWriteRequest>>()
        val attempts = mutableListOf<Int>()
        val unused = Proxy.newProxyInstance(LassoApi::class.java.classLoader, arrayOf(LassoApi::class.java)) { _, method, _ ->
            error("Unexpected API call: ${method.name}")
        } as LassoApi
        val api = object : LassoApi by unused {
            override suspend fun getClientDirectory() = listOf(client)
            override suspend fun getClients() = listOf(client)
            override suspend fun getEmployees() = listOf(employee)
            override suspend fun getServices() = listOf(manicure)
            override suspend fun getClientDetails(id: Int): ClientDetails {
                detailsRequests += id
                return details.await()
            }
            override suspend fun getSale(id: Int): SaleApiResponse {
                assertEquals(sale.id, id)
                return checkoutSale
            }
            override suspend fun addSalePayments(saleId: Int, request: SalePaymentsAddApiRequest): SaleApiResponse {
                assertEquals(sale.id, saleId)
                salePayments += request.payments
                val paid = 80.0 + salePayments.flatten().sumOf(Payment::total)
                checkoutSale = checkoutSale.copy(
                    payments = checkoutSale.payments + request.payments.map {
                        PaymentApiResponse(total = it.total.formatCurrency(true), paymentType = it.paymentType)
                    },
                    paidTotal = paid.formatCurrency(true),
                    balanceDue = (130.0 - paid).formatCurrency(true),
                    isPaid = paid == 130.0,
                )
                return checkoutSale
            }
            override suspend fun editAppointment(id: Int, request: AppointmentWriteRequest): SavedAppointment {
                appointmentEdits += id to request
                return appointment.copy(notes = request.notes)
            }
            override suspend fun deleteAppointment(id: Int): MessageResponse {
                deletedAppointments += id
                return MessageResponse("Cita eliminada")
            }
            override suspend fun disableClient(id: Int) {
                attempts += id
                if (attempts.size == 1) throw LassoApiException("No se pudo desactivar el cliente", 500)
            }
        }
        val owner = object : ViewModelStoreOwner { override val viewModelStore = ViewModelStore() }
        val app = koinApplication {
            modules(module {
                single<LassoApi> { api }
                single { SessionRepository(dao) }
                factory { ClientsViewModel(get()) }
                factory { SalePaymentsViewModel(get<LassoApi>()) }
            })
        }
        try {
            setContent {
                KoinIsolatedContext(app) {
                    CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                        MaterialTheme { ClientsScreen() }
                    }
                }
            }
            onNodeWithContentDescription("Editar cliente").assertDoesNotExist()
            onNode(hasText(client.name) and hasClickAction()).performClick()
            onNodeWithText("Editar cliente").assertIsDisplayed()
            onNodeWithContentDescription("Cargando historial de citas").performScrollTo().assertIsDisplayed()
            onNodeWithContentDescription("Cargando historial de ventas").performScrollTo().assertIsDisplayed()
            onNodeWithText("Guardar").performScrollTo().assertIsEnabled()
            runOnIdle {
                assertEquals(listOf(client.id), detailsRequests)
                details.complete(ClientDetails(client, listOf(appointment), listOf(sale), canViewSales = true))
            }
            onNode(hasText("Historial de citas") and hasText("Administra las citas de este cliente"))
                .performScrollTo().performClick()
            onNodeWithText("Total de citas").assertIsDisplayed()
            onNodeWithText("1").assertIsDisplayed()
            onNodeWithText("Esta semana").performClick()
            onNodeWithText("No hay citas en este periodo").assertIsDisplayed()
            onNodeWithText("0").assertIsDisplayed()
            onNodeWithText("Este mes").performClick()
            onNodeWithText("No hay citas en este periodo").assertIsDisplayed()
            onNodeWithText("Personalizado").performScrollTo().performClick()
            onNodeWithText("OK").performClick()
            onNodeWithText("Personalizado").assertIsSelected()
            onNodeWithText("No hay citas en este periodo").assertIsDisplayed()
            onNodeWithText("Todas").performClick()
            onNodeWithText("Usar el esmalte rojo").assertIsDisplayed()
            onNodeWithText("Editar").performClick()
            onNodeWithText("Editar cita").assertIsDisplayed()
            onNode(hasSetTextAction() and hasText("Usar el esmalte rojo"))
                .performScrollTo().performTextReplacement("Usar el esmalte azul")
            onAllNodesWithText("Guardar").onLast().assertIsEnabled().performClick()
            onNodeWithText("Usar el esmalte azul").assertIsDisplayed()
            onNodeWithText("Eliminar").performClick()
            onNodeWithText("Eliminar cita").assertIsDisplayed()
            runOnIdle {
                assertEquals(emptyList(), deletedAppointments)
                assertEquals(appointment.id, appointmentEdits.single().first)
                assertEquals("Usar el esmalte azul", appointmentEdits.single().second.notes)
            }
            onAllNodesWithText("Eliminar").onLast().performClick()
            onNodeWithText("Este cliente todavía no tiene citas pasadas").assertIsDisplayed()
            runOnIdle {
                assertEquals(listOf(appointment.id), deletedAppointments)
                assertEquals(listOf(client.id), detailsRequests)
            }
            onNodeWithContentDescription("Cerrar historial de citas").performClick()
            onNode(hasText("Historial de ventas") and hasText("Administra las ventas de este cliente"))
                .performScrollTo().performClick()
            onNodeWithText("Total de ventas").assertIsDisplayed()
            onNodeWithText("Por método de pago").assertIsDisplayed()
            onNodeWithText("• Manicure").performScrollTo().assertIsDisplayed()
            onNodeWithText("Hoy").performScrollTo().performClick().assertIsSelected()
            onNodeWithText("No hay ventas en este periodo").performScrollTo().assertIsDisplayed()
            onNodeWithText("Personalizado").performScrollTo().performClick()
            onNodeWithText("OK").performClick()
            onNodeWithText("Personalizado").assertIsSelected()
            onNodeWithText("No hay ventas en este periodo").assertIsDisplayed()
            onNodeWithText("Todas").performScrollTo().performClick().assertIsSelected()
            onNodeWithText("• Manicure").performScrollTo().assertIsDisplayed()
            onNodeWithText("Pago parcial - Restante $50.00").performScrollTo().assertIsDisplayed()
            onNodeWithText("Registrar pago").performScrollTo().performClick()
            onNodeWithText("Agregar pago").assertIsDisplayed()
            onAllNodesWithText("Efectivo").onLast().performScrollTo().performClick()
            onNode(hasSetTextAction() and hasText("50.00")).performTextReplacement("20.00")
            onNodeWithText("Confirmar pago en Efectivo").assertIsDisplayed().performClick()
            onNodeWithText("¡Pago registrado!").assertIsDisplayed()
            onAllNodesWithContentDescription("Cerrar").onLast().performClick()
            onNodeWithText("Pago parcial - Restante $30.00").assertExists()
            onNodeWithText("Registrar pago").performScrollTo().performClick()
            onAllNodesWithText("Efectivo").onLast().performScrollTo().performClick()
            onNode(hasSetTextAction() and hasText("30.00")).assertExists()
            onNodeWithText("Confirmar pago en Efectivo").assertIsDisplayed().performClick()
            onNodeWithText("¡Pago registrado!").assertIsDisplayed()
            onAllNodesWithContentDescription("Cerrar").onLast().performClick()
            onNodeWithText("Pago parcial", substring = true).assertDoesNotExist()
            onNodeWithText("Registrar pago").assertDoesNotExist()
            runOnIdle {
                assertEquals(listOf(listOf(Payment(20.0, "cash")), listOf(Payment(30.0, "cash"))), salePayments)
                assertEquals(listOf(client.id), detailsRequests)
            }
            onNodeWithContentDescription("Cerrar historial de ventas").performClick()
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

    @Test
    fun salesHistoryShowsPermissionMessageWhenSalesAreUnavailable() = runDesktopComposeUiTest {
        setContent {
            MaterialTheme {
                ClientSalesHistoryDialog(sales = emptyList(), canViewSales = false, onDismiss = {}, onSaleUpdated = {})
            }
        }
        onNodeWithText("No tienes permiso para ver ventas.").assertIsDisplayed()
        onNodeWithText("Total de ventas").assertDoesNotExist()
    }
}
