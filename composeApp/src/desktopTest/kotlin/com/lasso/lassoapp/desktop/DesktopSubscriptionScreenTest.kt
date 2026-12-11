package com.lasso.lassoapp.desktop

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.Density
import com.lasso.lassoapp.data.remote.endpoints.SalesUsage
import com.lasso.lassoapp.desktop.subscription.DesktopBillingStatus
import com.lasso.lassoapp.desktop.subscription.DesktopSubscriptionScreen
import com.lasso.lassoapp.model.room.Session
import com.lasso.lassoapp.ui.theme.*
import org.junit.Test
import java.io.File
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class DesktopSubscriptionScreenTest {
    private val session = Session(partnerId = 1, employeeId = 2, partnerName = "Lasso Studio", employeeName = "Ana", employeeRole = "administrador", token = "test")

    @Test fun trialScreenUsesRealAllowanceAndActions() = runDesktopComposeUiTest(width = 1487, height = 1058) {
        var upgrades = 0
        var calendar = 0
        var contacts = 0
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f)) {
                MaterialTheme(colorScheme = LightLassoColorScheme, typography = lassoTypography()) {
                    DesktopSubscriptionScreen(
                        session,
                        SalesUsage(40, 50, 10, true),
                        DesktopBillingStatus(),
                        false,
                        false,
                        null,
                        null,
                        onCalendar = { calendar++ },
                        onRefresh = {},
                        onPremium = { upgrades++ },
                        onContact = { contacts++ })
                }
            }
        }
        onNodeWithText("Cuenta").assertDoesNotExist()
        onNodeWithContentDescription("Cuenta").assertDoesNotExist()
        onNodeWithText("Te quedan 10 ventas de tu prueba gratuita").assertIsDisplayed()
        onNodeWithText("$200").assertIsDisplayed()
        capture("trial-reference")
        onNodeWithText("Obtener Premium").performClick()
        onNodeWithText("Continuar con Trial").performClick()
        onNodeWithText("Contáctanos").performClick()
        assertEquals(1, upgrades)
        assertEquals(1, calendar)
        assertEquals(1, contacts)
    }

    @Test fun minimumWindowCanScrollToActionsAndRestrictsEmployees() = runDesktopComposeUiTest(width = 1000, height = 680) {
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f)) {
                MaterialTheme(colorScheme = LightLassoColorScheme, typography = lassoTypography()) {
                    DesktopSubscriptionScreen(
                        session.copy(employeeRole = "empleado"),
                        SalesUsage(90, 100, 10, true),
                        null,
                        false,
                        false,
                        null,
                        null,
                        {},
                        {},
                        {},
                        {})
                }
            }
        }
        onNodeWithText("Has usado 90 de 100 ventas").assertIsDisplayed()
        onNodeWithText("Obtener Premium").performScrollTo().assertIsDisplayed().assertIsNotEnabled()
        capture("trial-minimum-window")
        onNodeWithText("Solo un administrador puede gestionar la suscripción de tu negocio.").performScrollTo().assertIsDisplayed()
    }

    @Test fun premiumAccountShowsManagementInsteadOfCheckout() = runDesktopComposeUiTest(width = 1440, height = 900) {
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f)) {
                MaterialTheme(colorScheme = LightLassoColorScheme, typography = lassoTypography()) {
                    DesktopSubscriptionScreen(
                        session, SalesUsage(120, null, null, true),
                        DesktopBillingStatus("stripe", "active"),
                        false, false, null, null, {}, {}, {}, {})
                }
            }
        }
        onNodeWithText("Tu plan Premium está activo").assertIsDisplayed()
        onNodeWithText("Administrar suscripción").performScrollTo().assertIsEnabled()
        onNodeWithText("Volver al calendario").assertIsDisplayed()
        capture("premium-active")
    }

    private fun ComposeUiTest.capture(name: String) {
        waitForIdle()
        val bitmap = onRoot().captureToImage().asSkiaBitmap()
        val directory = File("build/subscription-screenshots").apply { mkdirs() }
        org.jetbrains.skia.Image.makeFromBitmap(bitmap).encodeToData()?.use { File(directory, "$name.png").writeBytes(it.bytes) }
    }
}
