package com.lasso.lassoapp.desktop

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.graphics.asSkiaBitmap
import com.lasso.lassoapp.data.remote.endpoints.SalesUsage
import com.lasso.lassoapp.desktop.subscription.*
import org.junit.Test
import java.io.File
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class DesktopTrialNoticeTest {
    private class Billing(private val result: SalesUsage?, private val fail: Boolean = false) : DesktopBillingApi {
        var calls = 0
        override suspend fun usage(): SalesUsage {
            calls++
            check(!fail) { "Offline" }
            return requireNotNull(result)
        }
        override suspend fun status() = DesktopBillingStatus()
        override suspend fun checkout(): BillingLink = error("Must open the plan screen first")
        override suspend fun portal(): BillingLink = error("Must open the plan screen first")
    }

    @Test fun trialUsesRemainingSalesAndPremiumOpensPlanOnce() = runDesktopComposeUiTest {
        val api = Billing(SalesUsage(43, 50, 7, true))
        var premium = 0
        setContent {
            var dismissed by remember { mutableStateOf(false) }
            MaterialTheme {
                if (!dismissed) DesktopTrialNotice(api, { dismissed = true }, { premium++; dismissed = true })
            }
        }
        onNodeWithText("7").assertIsDisplayed()
        val bitmap = onNode(isDialog()).captureToImage().asSkiaBitmap()
        val directory = File("build/subscription-screenshots").apply { mkdirs() }
        org.jetbrains.skia.Image.makeFromBitmap(bitmap).encodeToData()?.use {
            File(directory, "trial-startup-dialog.png").writeBytes(it.bytes)
        }
        onNodeWithText("Ver Plan Premium").performClick()
        onNodeWithText("¡Atención!").assertDoesNotExist()
        assertEquals(1, premium)
        assertEquals(1, api.calls)
    }

    @Test fun continueDismissesExhaustedTrial() = dismissTrial("Continuar con Trial")
    @Test fun closeDismissesExhaustedTrial() = dismissTrial(null)

    private fun dismissTrial(button: String?) = runDesktopComposeUiTest {
        val api = Billing(SalesUsage(50, 50, 0, false))
        setContent {
            var dismissed by remember { mutableStateOf(false) }
            MaterialTheme { if (!dismissed) DesktopTrialNotice(api, { dismissed = true }, {}) }
        }
        onNodeWithText("0").assertIsDisplayed()
        if (button != null) onNodeWithText(button).performClick()
        else onNodeWithContentDescription("Cerrar aviso Trial").performClick()
        onNodeWithText("¡Atención!").assertDoesNotExist()
        assertEquals(1, api.calls)
    }

    @Test fun premiumDoesNotShowTrialNotice() = assertNoNotice(Billing(SalesUsage(120, null, null, true)))
    @Test fun unavailableUsageDoesNotShowTrialNotice() = assertNoNotice(Billing(null, fail = true))

    private fun assertNoNotice(api: Billing) = runDesktopComposeUiTest {
        setContent { MaterialTheme { DesktopTrialNotice(api, {}, {}) } }
        waitForIdle()
        assertEquals(1, api.calls)
        onNodeWithText("¡Atención!").assertDoesNotExist()
    }
}
