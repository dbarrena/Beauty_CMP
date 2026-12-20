package com.lasso.lassoapp.desktop

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.runDesktopComposeUiTest
import com.lasso.lassoapp.screens.utils.CalendarDateRangeDialog
import com.lasso.lassoapp.ui.theme.LightLassoColorScheme
import com.lasso.lassoapp.ui.theme.lassoTypography
import com.lasso.lassoapp.utils.formatFullDateSpanish
import com.lasso.lassoapp.utils.toEpochMilliseconds
import kotlinx.datetime.LocalDate
import org.junit.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class CalendarDateRangeDialogTest {
    @Test
    fun confirmsRangeAcrossMonthsAndDiscardsCancelledEdits() = runDesktopComposeUiTest(width = 390, height = 844) {
        val initial = LocalDate(2026, 12, 1).toEpochMilliseconds()..
            LocalDate(2026, 12, 31).toEpochMilliseconds()
        val start = LocalDate(2026, 12, 14)
        val end = LocalDate(2027, 1, 5)
        val januaryFirst = LocalDate(2027, 1, 1)
        val open = mutableStateOf(true)
        var applied = initial
        setContent {
            MaterialTheme(colorScheme = LightLassoColorScheme, typography = lassoTypography()) {
                if (open.value) {
                    CalendarDateRangeDialog(
                        onDismiss = { open.value = false },
                        onConfirm = { from, through ->
                            applied = from..through
                            open.value = false
                        },
                        initialStartMillis = applied.first,
                        initialEndMillis = applied.last,
                    )
                }
            }
        }

        val startDay = onNodeWithContentDescription(start.formatFullDateSpanish())
        val endDay = onNodeWithContentDescription(end.formatFullDateSpanish())
        val confirm = onNodeWithText("Aplicar")
        onNodeWithText("1-31 dic 2026").assertIsDisplayed()
        onNodeWithText("Diciembre 2026").assertIsDisplayed()
        startDay.performClick()
        onNodeWithText("14 dic 2026").assertIsDisplayed()
        confirm.assertIsNotEnabled()
        val monthList = onNode(hasScrollToIndexAction())
        val laterJanuaryDay = LocalDate(2027, 1, 12)
        monthList.performScrollToNode(hasContentDescription(laterJanuaryDay.formatFullDateSpanish()))
        monthList.performScrollToNode(hasContentDescription(end.formatFullDateSpanish()))
        onNodeWithText("Enero 2027").assertIsDisplayed()
        endDay.performClick().assertIsSelected()
        onNodeWithText("14 dic 2026 - 5 ene 2027").assertIsDisplayed()
        onNodeWithContentDescription(januaryFirst.formatFullDateSpanish()).assertIsSelected()
        onNodeWithText("Dom").assertIsDisplayed()
        confirm.assertIsDisplayed()
        confirm.performClick()

        val expected = start.toEpochMilliseconds()..end.toEpochMilliseconds()
        runOnIdle {
            assertEquals(expected, applied)
            open.value = true
        }
        startDay.assertIsSelected().performClick()
        confirm.assertIsNotEnabled()
        onNodeWithText("Cancelar").performClick()
        runOnIdle {
            assertEquals(expected, applied)
            open.value = true
        }
        startDay.assertIsSelected()
        monthList.performScrollToNode(hasContentDescription(end.formatFullDateSpanish()))
        endDay.assertIsSelected()

        val februaryEnd = LocalDate(2027, 2, 5)
        runOnIdle { open.value = false }
        runOnIdle {
            applied = end.toEpochMilliseconds()..februaryEnd.toEpochMilliseconds()
            open.value = true
        }
        onNodeWithText("5 ene - 5 feb 2027").assertIsDisplayed()
    }
}
