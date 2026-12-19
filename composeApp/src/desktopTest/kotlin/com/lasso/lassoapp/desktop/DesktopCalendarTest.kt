package com.lasso.lassoapp.desktop

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.mutableStateOf
import com.lasso.lassoapp.model.EmployeeAppointmentSchedule
import com.lasso.lassoapp.screens.calendar.CalendarScreenState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.lasso.lassoapp.desktop.calendar.DesktopCalendarTimeline
import com.lasso.lassoapp.desktop.calendar.monthGridDates
import com.lasso.lassoapp.model.Event
import com.lasso.lassoapp.screens.calendar.CalendarEvents
import com.lasso.lassoapp.screens.calendar.CalendarEventItem
import kotlinx.datetime.*
import org.junit.Rule
import org.junit.Test
import kotlin.test.*
import java.io.File

class DesktopCalendarTest {
    @get:Rule val compose = createComposeRule()

    @Test fun startupFocusUsesLoadedColumnWidthsAndLeftmostAppointment() {
        val now = LocalDateTime(2026, 11, 12, 10, 0)
        val state = mutableStateOf(CalendarScreenState(selectedDate = now.date, isLoading = true))
        val vertical = ScrollState(0)
        var hourPixels = 0f
        val focusedRevision = mutableStateOf(0)
        compose.setContent {
            MaterialTheme {
                hourPixels = with(LocalDensity.current) { 80.dp.toPx() }
                Box(Modifier.requiredSize(900.dp, 600.dp)) {
                    DesktopCalendarTimeline(
                        state = state.value,
                        employees = state.value.employeeSchedules,
                        events = state.value.events,
                        now = now,
                        enabled = !state.value.isLoading,
                        vertical = vertical,
                        autoFocusEnabled = state.value.calendarLoadRevision != focusedRevision.value,
                        onOpenEvent = {},
                        onEmptySlot = { _, _, _ -> },
                        onMove = { _, _ -> },
                        onFocusComplete = { focusedRevision.value = it },
                    )
                }
            }
        }
        compose.mainClock.autoAdvance = false
        compose.runOnIdle {
            state.value = state.value.copy(
                isLoading = false,
                calendarLoadRevision = 1,
                employeeSchedules = (1..6).map { EmployeeAppointmentSchedule(it, "Employee $it") },
                events = listOf(
                    Event(1, "First appointment", Color.Green, now,
                        LocalDateTime(2026, 11, 12, 11, 0), employeeId = 2),
                    Event(2, "Later column", Color.Blue, LocalDateTime(2026, 11, 12, 8, 0),
                        LocalDateTime(2026, 11, 12, 9, 0), employeeId = 6),
                ),
            )
        }
        compose.mainClock.advanceTimeBy(1200)
        compose.onNodeWithText("First appointment").assertIsDisplayed()
        assertEquals(1, focusedRevision.value)
        assertTrue(kotlin.math.abs((hourPixels * 4.75f).toInt() - vertical.value) <= 1)
    }
    @Test fun employeeColumnsExpandInPlaceWhenMiddleEmployeeIsDeselected() {
        val allEmployees = listOf(
            EmployeeAppointmentSchedule(1, "Ana"),
            EmployeeAppointmentSchedule(2, "Bea"),
            EmployeeAppointmentSchedule(3, "Cora"),
        )
        val employees = mutableStateOf(allEmployees)
        val vertical = ScrollState(160)
        val now = LocalDateTime(2026, 11, 12, 10, 0)
        compose.setContent {
            MaterialTheme {
                Box(Modifier.requiredSize(900.dp, 600.dp)) {
                    DesktopCalendarTimeline(
                        state = CalendarScreenState(selectedDate = now.date),
                        employees = employees.value,
                        events = emptyList(),
                        now = now,
                        enabled = true,
                        vertical = vertical,
                        autoFocusEnabled = false,
                        onOpenEvent = {},
                        onEmptySlot = { _, _, _ -> },
                        onMove = { _, _ -> },
                    )
                }
            }
        }
        fun center(name: String) = compose.onNodeWithText(name).fetchSemanticsNode().boundsInRoot.center.x
        val originalAna = center("Ana")
        val originalColumnWidth = center("Bea") - originalAna
        compose.mainClock.autoAdvance = false
        compose.runOnIdle { employees.value = allEmployees.filterNot { it.id == 2 } }
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithText("Bea").assertDoesNotExist()
        val expandingAna = center("Ana")
        val expandingColumnWidth = center("Cora") - expandingAna
        assertTrue(expandingColumnWidth > originalColumnWidth)
        assertTrue(expandingColumnWidth < originalColumnWidth * 1.5f)
        compose.mainClock.advanceTimeBy(400)
        val expandedAna = center("Ana")
        val expandedColumnWidth = center("Cora") - expandedAna
        assertEquals(originalColumnWidth * 1.5f, expandedColumnWidth, 2f)
        assertTrue(expandedAna > originalAna)
        assertTrue(expandedAna > expandingAna)
        assertEquals(160, vertical.value)

        compose.runOnIdle { employees.value = allEmployees }
        compose.mainClock.advanceTimeBy(400)
        compose.onNodeWithText("Bea").assertIsDisplayed()
        assertEquals(originalColumnWidth, center("Bea") - center("Ana"), 2f)
    }
    @Test fun appointmentNotesAppearBelowHoursAndFitCalendarCards() {
        val start = LocalDateTime(2026, 11, 12, 10, 0)
        compose.setContent {
            MaterialTheme {
                Column(Modifier.width(300.dp)) {
                    listOf(60, 30, 15).forEach { minutes ->
                        Box(Modifier.fillMaxWidth().height((minutes * 80f / 60f).dp).testTag("card-$minutes")) {
                            CalendarEventItem(Event(1, "Mariana", Color(0xFF7C57AA), start,
                                LocalDateTime(2026, 11, 12, if (minutes == 60) 11 else 10, minutes % 60),
                                description = "Corte, Peinado", notes = "Nota para $minutes minutos"), compactShortEvents = true)
                        }
                    }
                }
            }
        }
        listOf(60, 30, 15).forEach { minutes ->
            val note = compose.onNodeWithText("Nota para $minutes minutos", useUnmergedTree = true)
            note.assertIsDisplayed()
            assertTrue(note.fetchSemanticsNode().boundsInRoot.bottom <= compose.onNodeWithTag("card-$minutes").fetchSemanticsNode().boundsInRoot.bottom)
        }
        val bitmap = compose.onRoot().captureToImage().asSkiaBitmap()
        val directory = File("build/calendar-screenshots").apply { mkdirs() }
        org.jetbrains.skia.Image.makeFromBitmap(bitmap).encodeToData()?.use { File(directory, "appointment-notes.png").writeBytes(it.bytes) }
    }

    @Test fun monthPickerCrossesYearBoundaryAndUsesMondayFirst() {
        val dates = monthGridDates(LocalDate(2027, 1, 15))
        assertEquals(LocalDate(2026, 12, 28), dates.first())
        assertEquals(DayOfWeek.MONDAY, dates.first().dayOfWeek)
        assertEquals(42, dates.size)
        assertEquals(31, dates.count { it.month == Month.JANUARY })
    }

    @Test fun mouseClickCreatesCorrectSlotAfterOuterTimelineScroll() {
        var selected: Int? = null
        var slotPixels = 0f
        compose.setContent {
            MaterialTheme {
                val scroll = rememberScrollState(initial = 160)
                slotPixels = with(LocalDensity.current) { 20.dp.toPx() }
                Box(Modifier.width(300.dp).height(400.dp).testTag("viewport").verticalScroll(scroll)) {
                    CalendarEvents(80.dp, scroll, emptyList(), onEmptySlotClick = { selected = it },
                        scrollInternally = false, modifier = Modifier.width(300.dp).height(1500.dp))
                }
            }
        }
        compose.onNodeWithTag("viewport").performMouseInput { click(Offset(120f, slotPixels)) }
        compose.runOnIdle {
            // scroll is 160 physical pixels; obtain density-independent expected value from slotPixels.
            val minutes = 300 + (((160f + slotPixels) / (slotPixels * 2)).toInt() * 30)
            assertEquals(minutes, selected)
        }
    }

    @Test fun visibleAppointmentTapsOpenTheEditor() {
        val start = LocalDateTime(2026, 11, 7, 8, 0)
        val end = LocalDateTime(2026, 11, 7, 9, 0)
        val ownAppointment = Event(1, "Mariana", Color.Green, start, end, employeeId = 1)
        val otherAppointment = Event(2, "Lucía", Color.Blue, start, end, employeeId = 2)
        val employees = listOf(EmployeeAppointmentSchedule(1, "Ana"), EmployeeAppointmentSchedule(2, "Bea"))
        var opened: Event? = null
        var emptySlotTaps = 0

        compose.setContent {
            MaterialTheme {
                Box(Modifier.requiredSize(900.dp, 600.dp)) {
                    DesktopCalendarTimeline(
                        state = CalendarScreenState(selectedDate = start.date, currentEmployeeId = 1),
                        employees = employees,
                        events = listOf(ownAppointment, otherAppointment),
                        now = start,
                        enabled = true,
                        vertical = rememberScrollState(),
                        autoFocusEnabled = false,
                        onOpenEvent = { opened = it },
                        onEmptySlot = { _, _, _ -> emptySlotTaps++ },
                        onMove = { _, _ -> },
                    )
                }
            }
        }

        compose.onNodeWithText("Lucía").assertIsDisplayed().assertHasClickAction().performMouseInput { click() }
        compose.runOnIdle {
            assertEquals(otherAppointment, opened)
            assertEquals(0, emptySlotTaps)
        }
        compose.onNodeWithText("Mariana").assertHasClickAction().performMouseInput { click() }
        compose.runOnIdle { assertEquals(ownAppointment, opened) }
    }

    @Test fun blockedSlotDragsIndependentlyAndClickStillEdits() {
        var moved: Event? = null
        var minutes: Int? = null
        var edits = 0
        var hourPixels = 0f
        val event = Event(name = "Comida", color = Color.Gray, employeeId = 1, calendarBlockId = 50,
            start = LocalDateTime(2026, 11, 7, 8, 0), end = LocalDateTime(2026, 11, 7, 9, 0))
        val other = event.copy(name = "Descanso", calendarBlockId = 51,
            start = LocalDateTime(2026, 11, 7, 10, 0), end = LocalDateTime(2026, 11, 7, 11, 0))
        compose.setContent {
            MaterialTheme {
                hourPixels = with(LocalDensity.current) { 80.dp.toPx() }
                CalendarEvents(80.dp, rememberScrollState(), listOf(event, other),
                    modifier = Modifier.width(300.dp).height(600.dp), dragEnabled = true,
                    dragAfterLongPress = false, onEditAppointment = { edits++ },
                    onAppointmentMoved = { dropped, start -> moved = dropped; minutes = start })
            }
        }
        compose.onNodeWithText("Comida").performMouseInput { click() }
        compose.onNodeWithText("Comida").performMouseInput {
            moveTo(center)
            press()
            moveBy(Offset(0f, hourPixels / 4), delayMillis = 100)
            moveBy(Offset(0f, hourPixels / 4), delayMillis = 100)
        }
        compose.onAllNodes(isNotEnabled()).assertCountEquals(1)
        compose.onNodeWithContentDescription("Descanso, 10:00 - 11:00").assertIsDisplayed()
        compose.onNodeWithText("Comida").performMouseInput { release() }
        compose.runOnIdle {
            assertEquals(event, moved)
            assertNotNull(minutes)
            assertEquals(0, minutes!! % 15)
            assertTrue(minutes!! > 480)
            assertEquals(1, edits)
        }
    }

    @Test fun mouseDragSnapsWithoutLongPressAndClickStillEdits() {
        var moved: Int? = null
        var edits = 0
        var hourPixels = 0f
        val event = Event(1, "Ana", Color(0xFF00D1AD), LocalDateTime(2026, 11, 7, 8, 0),
            LocalDateTime(2026, 11, 7, 9, 0), "Manicure", 1)
        compose.setContent {
            MaterialTheme {
                hourPixels = with(LocalDensity.current) { 80.dp.toPx() }
                CalendarEvents(80.dp, rememberScrollState(), listOf(event),
                    modifier = Modifier.width(300.dp).height(600.dp), dragEnabled = true,
                    dragAfterLongPress = false, onEditAppointment = { edits++ }, onAppointmentMoved = { _, minutes -> moved = minutes })
            }
        }
        compose.onNodeWithText("Ana").performMouseInput { click() }
        compose.runOnIdle { assertEquals(1, edits) }
        compose.onNodeWithText("Ana").performMouseInput {
            moveTo(center)
            press()
            moveBy(Offset(0f, hourPixels / 2), delayMillis = 100)
            moveBy(Offset(0f, hourPixels / 2), delayMillis = 100)
            release()
        }
        compose.runOnIdle {
            assertNotNull(moved)
            assertEquals(0, moved!! % 15)
            assertTrue(moved!! > 480)
            assertEquals(1, edits)
        }
    }
}
