package com.lasso.lassoapp.desktop

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runDesktopComposeUiTest
import com.lasso.lassoapp.screens.calendar.CalendarPickerDialog
import kotlinx.datetime.LocalDate
import org.junit.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class AgendaDayPickerTest {
    @Test
    fun keepsFooterInPlaceAndSelectsADateInTheSixthWeek() = runDesktopComposeUiTest(width = 390, height = 844) {
        var confirmedDate: LocalDate? = null
        setContent {
            MaterialTheme {
                CalendarPickerDialog(
                    initialDate = LocalDate(2026, 12, 19),
                    onDismiss = {},
                    onConfirm = { confirmedDate = it },
                    agendaNavigation = true,
                )
            }
        }

        onNodeWithText("Diciembre 2026").assertIsDisplayed()
        onNodeWithText("Cancelar").assertIsDisplayed()
        val confirm = onNodeWithText("Aplicar").assertIsDisplayed()
        val footerTop = confirm.fetchSemanticsNode().boundsInRoot.top
        onNodeWithContentDescription("Next Month").performClick()

        onNodeWithText("Enero 2027").assertIsDisplayed()
        assertEquals(footerTop, confirm.fetchSemanticsNode().boundsInRoot.top)
        onNodeWithText("31").assertIsDisplayed().performClick()
        confirm.performClick()
        runOnIdle { assertEquals(LocalDate(2027, 1, 31), confirmedDate) }
    }
}
