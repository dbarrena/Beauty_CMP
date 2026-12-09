package com.lasso.lassoapp.desktop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import com.lasso.lassoapp.screens.pos.v2.checkout_dialog.CheckoutDialogViewModelV2.CheckoutDialogState
import com.lasso.lassoapp.screens.pos.v2.checkout_dialog.CheckoutPaymentMethod
import com.lasso.lassoapp.screens.pos.v2.checkout_dialog.payment_amount.CheckoutSplitPaymentContent
import com.lasso.lassoapp.screens.utils.LassoDialogFrame
import com.lasso.lassoapp.ui.theme.LightLassoColorScheme
import com.lasso.lassoapp.ui.theme.lassoTypography
import org.junit.Test
import java.io.File
import kotlin.test.assertEquals
import com.lasso.lassoapp.screens.pos.v2.checkout_dialog.CheckoutPayment

@OptIn(ExperimentalTestApi::class)
class DesktopPaymentLoadingTest {
    @Test fun partialPaymentsAreEnabledAndOverpaymentsRemainDisabled() = runDesktopComposeUiTest(width = 1000, height = 680) {
        val submissions = mutableListOf<List<CheckoutPayment>>()
        setContent {
            MaterialTheme(colorScheme = LightLassoColorScheme, typography = lassoTypography()) {
                LassoDialogFrame(onDismiss = {}) {
                    CheckoutSplitPaymentContent(totalPrice = 450.0, onBack = {}, onClose = {},
                        onRegisterSale = { submissions.add(it) }, onSelectEmployee = {},
                        checkoutPaymentMethod = CheckoutPaymentMethod.Cash,
                        state = CheckoutDialogState(), showEmployeeSelector = false)
                }
            }
        }
        onNode(hasSetTextAction()).performTextReplacement("120.00")
        onNodeWithText("Confirmar pago en Efectivo").assertIsEnabled().performClick()
        assertEquals(120.0, submissions.single().single().total)
        onNode(hasSetTextAction()).performTextReplacement("450.01")
        onNodeWithText("Confirmar pago en Efectivo").assertIsNotEnabled()
        onNode(hasSetTextAction()).performTextReplacement("0")
        onNodeWithText("Guardar sin pago").assertIsEnabled().performClick()
        assertEquals(emptyList(), submissions.last())
    }

    @Test fun hoveredPaymentButtonBecomesDisabledWhileSubmitting() = runDesktopComposeUiTest(width = 1000, height = 680) {
        var submissions = 0
        setContent {
            var loading by remember { mutableStateOf(false) }
            MaterialTheme(colorScheme = LightLassoColorScheme, typography = lassoTypography()) {
                Box(Modifier.requiredSize(1000.dp, 680.dp)) {
                    LassoDialogFrame(onDismiss = {}) {
                        CheckoutSplitPaymentContent(totalPrice = 450.0, onBack = {}, onClose = {},
                            onRegisterSale = { submissions++; loading = true }, onSelectEmployee = {},
                            checkoutPaymentMethod = CheckoutPaymentMethod.Cash,
                            state = CheckoutDialogState(isLoading = loading, isSubmitting = loading),
                            showEmployeeSelector = false)
                    }
                }
            }
        }
        onNodeWithText("Confirmar pago en Efectivo").performMouseInput { moveTo(center) }
        mainClock.advanceTimeBy(500)
        onNodeWithText("Confirmar pago en Efectivo").performMouseInput { click() }
        mainClock.advanceTimeBy(32)
        onNodeWithText("Registrando…").assertIsDisplayed().assertIsNotEnabled()
        onNodeWithText("Registrando…").performMouseInput { click() }
        assertEquals(1, submissions)
        val roots = onAllNodes(isRoot())
        val bitmap = roots[roots.fetchSemanticsNodes().lastIndex].captureToImage().asSkiaBitmap()
        val directory = File("build/desktop-screenshots").apply { mkdirs() }
        org.jetbrains.skia.Image.makeFromBitmap(bitmap).encodeToData()?.use {
            File(directory, "desktop-payment-loading.png").writeBytes(it.bytes)
        }
    }
}
