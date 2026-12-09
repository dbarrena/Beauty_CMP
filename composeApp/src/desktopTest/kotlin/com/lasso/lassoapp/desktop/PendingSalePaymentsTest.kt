package com.lasso.lassoapp.desktop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.lasso.lassoapp.data.remote.LassoApi
import com.lasso.lassoapp.model.*
import com.lasso.lassoapp.screens.calendar.dialog.AppointmentDialog
import com.lasso.lassoapp.screens.utils.toLocalDateString
import com.lasso.lassoapp.screens.pos.v2.checkout_dialog.SalePaymentsViewModel
import com.lasso.lassoapp.ui.theme.LightLassoColorScheme
import kotlinx.datetime.LocalDate
import org.junit.Test
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import java.io.File
import java.lang.reflect.Proxy
import kotlin.test.*

@OptIn(ExperimentalTestApi::class)
class PendingSalePaymentsTest {
    @Test fun appointmentOpensExistingSaleAndAddsOnlyNewPayment() = runPaymentFlow(1000, 1100)
    @Test fun smallDialogSupportsPartialPaymentAndSettlement() = runPaymentFlow(390, 844)
    @Test fun appointmentHidesPendingSalesWithoutPermission() = runPaymentFlow(1000, 1100, canViewSales = false)
    @Test fun cartCanCreateNewSaleWhileBalanceIsPending() = runPaymentFlow(390, 844, chooseNewSale = true)

    private fun runPaymentFlow(
        width: Int,
        height: Int,
        canViewSales: Boolean = true,
        chooseNewSale: Boolean = false,
    ) = runDesktopComposeUiTest(width = width, height = height) {
        val client = Client(4, "Mariana", partnerId = 7)
        val service = Service("Coloración y corte", id = 3, price = "100.00", commissionPercentage = null)
        var sale = SaleApiResponse(1048, "$100.00", discountAmount = "$10.00", clientId = 4,
            clientName = "Mariana", partnerId = 7, createdAt = 1796400000000L, updatedAt = null,
            saleDetails = listOf(SaleDetailApiResponse(1, 1048, "service", 3, 1, "$100.00", 100, null, service = service)),
            payments = listOf(PaymentApiResponse(id = 10, total = "$40.00", paymentType = "cash", cashClosureId = 3)),
            netTotal = "$90.00", paidTotal = "$40.00", balanceDue = "$50.00", isPaid = false)
        val additions = mutableListOf<SalePaymentsAddApiRequest>()
        var posOpenCount = 0
        val saleDate = sale.createdAt.toLocalDateString()
        val api = Proxy.newProxyInstance(LassoApi::class.java.classLoader, arrayOf(LassoApi::class.java)) { proxy, method, args ->
            when (method.name) {
                "equals" -> proxy === args[0]
                "hashCode" -> System.identityHashCode(proxy)
                "getClients" -> listOf(client)
                "getSale" -> { assertEquals(1048, args[0]); sale }
                "addSalePayments" -> {
                    assertEquals(1048, args[0])
                    val request = args[1] as SalePaymentsAddApiRequest
                    additions.add(request)
                    val added = request.payments.sumOf { it.total }
                    sale = sale.copy(paidTotal = "$${sale.paidAmount + added}", balanceDue = "$${sale.pendingAmount - added}",
                        payments = sale.payments + request.payments.map { PaymentApiResponse(total = "$${it.total}", paymentType = it.paymentType) })
                    sale
                }
                else -> error("Unexpected API call: ${method.name}")
            }
        } as LassoApi
        val owner = object : ViewModelStoreOwner { override val viewModelStore = ViewModelStore() }
        val app = koinApplication { modules(module {
            single<LassoApi> { api }
            factory { SalePaymentsViewModel(get<LassoApi>()) }
        }) }
        try {
            setContent {
                KoinIsolatedContext(app) {
                    CompositionLocalProvider(LocalDensity provides Density(1f), LocalViewModelStoreOwner provides owner) {
                        MaterialTheme(colorScheme = LightLassoColorScheme) {
                            var appointment by remember { mutableStateOf(CalendarAppointment(10,
                                client = AppointmentClientSummary(4, "Mariana"), startsAt = 1796668800000L,
                                endsAt = 1796672400000L, pendingSales = listOf(sale))) }
                            Box(Modifier.requiredSize(width.dp, height.dp)) {
                                AppointmentDialog(appointment, 1,
                                    employees = listOf(Employee(1, "Ana", "ana@example.test", role = "administrador", partnerId = 7, updatedAt = null)),
                                    services = listOf(service), initialDate = LocalDate(2026, 12, 7),
                                    isSaving = false, isDeleting = false, onDismiss = {}, onEditClient = {}, onResult = {}, onDelete = {},
                                    onOpenPos = { posOpenCount++ },
                                    canViewPendingSales = canViewSales,
                                    onSalePaymentsUpdated = { appointment = appointment.withUpdatedSale(it) })
                            }
                        }
                    }
                }
            }
            onNodeWithContentDescription("Cobrar cita").assertIsDisplayed().performClick()
            if (!canViewSales) {
                onNodeWithText("Notas (opcional)").assertExists()
                onNodeWithText("Ventas pendientes").assertDoesNotExist()
                onNodeWithText(saleDate).assertDoesNotExist()
                onNodeWithText("El cliente tiene ventas pendientes").assertDoesNotExist()
                assertEquals(1, posOpenCount)
                return@runDesktopComposeUiTest
            }
            onNodeWithText("El cliente tiene ventas pendientes").assertIsDisplayed()
            assertEquals(0, posOpenCount)
            if (chooseNewSale) {
                capture("appointment-sale-choice-$width.png")
                onNodeWithContentDescription("Cerrar opciones de venta").performClick()
                onNodeWithText("El cliente tiene ventas pendientes").assertDoesNotExist()
                assertEquals(0, posOpenCount)
                onNodeWithContentDescription("Cobrar cita").performClick()
                onNodeWithText("Crear nueva venta").performClick()
                onNodeWithText("El cliente tiene ventas pendientes").assertDoesNotExist()
                assertEquals(1, posOpenCount)
                return@runDesktopComposeUiTest
            }
            onNodeWithText("Registrar pago").performClick()
            onNodeWithText("Ventas pendientes").assertIsDisplayed()
            onNodeWithText(saleDate).assertIsDisplayed()
            assertEquals(0, posOpenCount)
            onNodeWithText("Notas (opcional)").performScrollTo()
            assertTrue(onNodeWithText("Notas (opcional)").fetchSemanticsNode().boundsInRoot.top <
                onNodeWithText("Ventas pendientes").fetchSemanticsNode().boundsInRoot.top)
            assertTrue(onAllNodes(hasText("|", substring = true)).fetchSemanticsNodes().isEmpty())
            capture("appointment-pending-sales-$width.png")
            onNodeWithText(saleDate).performClick()
            waitUntil(timeoutMillis = 10_000) { onAllNodesWithText("Agregar pago").fetchSemanticsNodes().isNotEmpty() }
            onNodeWithText("Agregar pago").assertIsDisplayed()
            onNodeWithText("Efectivo", substring = false).performScrollTo().performClick()
            onNode(hasSetTextAction() and hasText("50.00")).performTextReplacement("20.00")
            onNodeWithText("Confirmar pago en Efectivo").assertIsEnabled()
            capture("existing-sale-partial-payment-$width.png")
            onNodeWithText("Confirmar pago en Efectivo").performClick()
            waitUntil(timeoutMillis = 10_000) { additions.isNotEmpty() }
            onNodeWithText("¡Pago registrado!").assertIsDisplayed()
            assertEquals(listOf(Payment(20.0, "cash")), additions.single().payments)
            assertEquals(10, sale.payments.first().id)
            assertEquals(3, sale.payments.first().cashClosureId)
            onAllNodesWithContentDescription("Cerrar").onLast().performClick()
            onNodeWithText(saleDate).performScrollTo()
            onAllNodesWithText("$30.00").onFirst().assertIsDisplayed()
            onNodeWithText(saleDate).performClick()
            onNodeWithText("Efectivo", substring = false).performScrollTo().performClick()
            onNodeWithText("Confirmar pago en Efectivo").performClick()
            waitUntil(timeoutMillis = 10_000) { additions.size == 2 }
            onNodeWithText("¡Pago registrado!").assertIsDisplayed()
            onAllNodesWithContentDescription("Cerrar").onLast().performClick()
            onNodeWithText(saleDate).assertDoesNotExist()
            assertEquals(0.0, sale.pendingAmount)
            assertEquals(listOf(Payment(30.0, "cash")), additions.last().payments)
            onNodeWithContentDescription("Cobrar cita").performClick()
            onNodeWithText("El cliente tiene ventas pendientes").assertDoesNotExist()
            assertEquals(1, posOpenCount)
        } finally { owner.viewModelStore.clear(); app.close() }
    }

    private fun DesktopComposeUiTest.capture(name: String) {
        val roots = onAllNodes(isRoot())
        val bitmap = roots[roots.fetchSemanticsNodes().lastIndex].captureToImage().asSkiaBitmap()
        val directory = File("build/desktop-screenshots").apply { mkdirs() }
        org.jetbrains.skia.Image.makeFromBitmap(bitmap).encodeToData()?.use { File(directory, name).writeBytes(it.bytes) }
    }
}
