package com.lasso.lassoapp.desktop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.text.TextRange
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
import com.lasso.lassoapp.screens.product_service.dialog.ProductServiceDialogViewModel
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpSend
import io.ktor.client.plugins.plugin
import org.junit.Test
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import java.io.File
import java.lang.reflect.Proxy
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class DesktopPosTest {
    @Test fun desktopSaleAndNavigation() = exercisePos(1440, 900)
    @Test fun minimumDesktopWindowKeepsCartAcrossSubscription() = exercisePos(936, 648)
    @Test fun minimumDesktopWindowAndCatalogRetry() = exercisePos(936, 648, failFirstLoad = true)

    private fun exercisePos(width: Int, height: Int, failFirstLoad: Boolean = false) = runDesktopComposeUiTest(width = width, height = height) {
        val session = Session(partnerId = 7, employeeId = 1, partnerName = "Lasso Studio", employeeName = "Ana",
            employeeRole = "administrador", token = "test-token")
        val dao = object : SessionDao {
            override suspend fun insert(value: Session) = 1L
            override suspend fun deleteAll() = 1
            override suspend fun getSession() = session
            override suspend fun getSessions() = listOf(session)
        }
        var failCatalog = failFirstLoad
        val sales = mutableListOf<Sale>()
        val products = mutableListOf(Product(id = 1, name = "Shampoo", price = "100", commissionPercentage = null, categoryId = 1))
        val employee = Employee(1, "Ana", "ana@example.test", role = "administrador", partnerId = 7, updatedAt = null)
        val api = Proxy.newProxyInstance(LassoApi::class.java.classLoader, arrayOf(LassoApi::class.java)) { _, method, args ->
            when (method.name) {
                "getAppointmentCalendar" -> AppointmentCalendarResponse(args[0] as Long, args[1] as Long, emptyList())
                "getProducts" -> {
                    if (failCatalog) { failCatalog = false; error("Catálogo no disponible") }
                    products.toList()
                }
                "getServices" -> listOf(Service(id = 1, name = "Corte", price = "250", commissionPercentage = null, categoryId = 2))
                "getProductCategories" -> listOf(ProductCategory(1, name = "Cuidado"), ProductCategory(2, name = "Cabello"))
                "getEmployees" -> listOf(employee)
                "registerSale" -> { sales.add(args[0] as Sale); Unit }
                "registerService" -> (args[0] as Service).copy(id = 2)
                else -> error("Unexpected call: ${method.name}")
            }
        } as LassoApi
        val billingClient = HttpClient(OkHttp).apply {
            // Exercise navigation even when billing is unavailable, without external requests.
            plugin(HttpSend).intercept { error("Billing unavailable in navigation test") }
        }
        val app = koinApplication { modules(module {
            single<HttpClient> { billingClient }
            single { SessionRepository(dao) }
            single<LassoApi> { api }
            factory { CalendarScreenViewModel(get(), get()) }
            factory { PosViewModel(get(), get()) }
            factory { CheckoutDialogViewModelV2(get(), get()) }
            factory { ProductServiceDialogViewModel(get()) }
        }) }
        try {
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(1f)) {
                    Box(Modifier.requiredSize(width.dp, height.dp)) { KoinIsolatedContext(app) { DesktopApp() } }
                }
            }
            waitUntil(timeoutMillis = 10_000) { onAllNodesWithContentDescription("Punto de Venta").fetchSemanticsNodes().isNotEmpty() }
            onNodeWithContentDescription("Punto de Venta").performClick().assertIsSelected()
            if (failFirstLoad) {
                onNodeWithText("Catálogo no disponible").assertIsDisplayed()
                onNodeWithText("Reintentar").performClick()
            }
            onNodeWithText("Tu carrito está vacío").assertIsDisplayed()
            onNodeWithText("Cobrar").assertIsNotEnabled()
            onNodeWithText("Nuevo").assertIsDisplayed()
            onNodeWithText("Todas").performClick()
            onNodeWithText("Cabello").performClick()
            onNodeWithText("Shampoo").assertDoesNotExist()
            onNodeWithText("Corte").assertIsDisplayed()
            onNodeWithText("Cabello").performClick()
            onNodeWithText("Todas").performClick()
            onNode(hasSetTextAction()).performTextInput("shamp")
            onNodeWithText("Corte").assertDoesNotExist()
            onNodeWithText("Shampoo").performClick()
            onNodeWithText("Corte").performClick()
            onAllNodesWithText("Shampoo")[0].performClick()
            onNodeWithText("Carrito (3)").assertIsDisplayed()
            capture("desktop-pos-$width")
            onNodeWithContentDescription("Suscripción").performClick().assertIsSelected()
            onNodeWithText("Elige el plan para tu negocio").assertIsDisplayed()
            onNodeWithText("Billing unavailable in navigation test").assertIsDisplayed()
            onAllNodesWithContentDescription("Calendario").assertCountEquals(1)
            onAllNodesWithContentDescription("Punto de Venta").assertCountEquals(1)
            onNodeWithContentDescription("Suscripción").assertIsSelected()
            onNodeWithContentDescription("Punto de Venta").performClick()
            onNodeWithText("Carrito (3)").assertIsDisplayed()
            onNodeWithText("Shampoo × 2").performClick()
            val quantity = onNodeWithContentDescription("Cantidad")
            quantity.performMouseInput { click() }
            quantity.assertIsFocused()
            quantity.assert(SemanticsMatcher.expectValue(SemanticsProperties.TextSelectionRange, TextRange(0, 1)))
            quantity.performTextInput("0")
            quantity.assertTextEquals("0")
            onNodeWithText("Confirmar cambios").assertIsNotEnabled()
            quantity.performTextReplacement("3")
            val price = onNodeWithContentDescription("Precio")
            price.performMouseInput { click() }
            price.performTextInput("80")
            onNodeWithText("Confirmar cambios").performClick()
            onNodeWithText("Carrito (4)").assertIsDisplayed()
            onNodeWithText("Cobrar").performClick()
            onNodeWithText("Aplicar Descuento").performScrollTo().performClick()
            onNode(hasSetTextAction() and hasAnyAncestor(isDialog())).performTextInput("40")
            onNodeWithText("Confirmar Descuento").performClick()
            onNodeWithText("Efectivo").performClick()
            onNodeWithText("Confirmar pago en Efectivo").performClick()
            waitUntil(timeoutMillis = 10_000) { onAllNodesWithText("¡Venta exitosa!").fetchSemanticsNodes().isNotEmpty() }
            assertEquals(1, sales.size)
            assertEquals(40.0, sales.single().discountAmount)
            assertEquals(450.0, sales.single().payments.sumOf { it.total })
            assertEquals(3, sales.single().saleDetails.first().quantity)
            assertEquals(80.0, sales.single().saleDetails.first().price)
            assertEquals(1, sales.single().saleDetails.first().employeeId)
            onNodeWithContentDescription("Cerrar").performClick()
            onNodeWithText("Tu carrito está vacío").assertIsDisplayed()
            onNodeWithText("Shampoo").performClick()
            onNodeWithText("Limpiar").performClick()
            onNodeWithText("¿Limpiar carrito?").assertIsDisplayed()
            onNodeWithText("Cancelar").performClick()
            onNodeWithText("Carrito (1)").assertIsDisplayed()
            onNodeWithContentDescription("Eliminar").performClick()
            onNodeWithText("Tu carrito está vacío").assertIsDisplayed()
            onNodeWithText("Nuevo").performClick()
            onNodeWithText("Nuevo Servicio").assertIsDisplayed()
            onNodeWithText("Cancelar").performClick()
        } finally { app.close(); billingClient.close() }
    }

    private fun ComposeUiTest.capture(name: String) {
        waitForIdle()
        val bitmap = onAllNodes(isRoot())[0].captureToImage().asSkiaBitmap()
        val directory = File("build/desktop-screenshots").apply { mkdirs() }
        org.jetbrains.skia.Image.makeFromBitmap(bitmap).encodeToData()?.use { File(directory, "$name.png").writeBytes(it.bytes) }
    }
}
