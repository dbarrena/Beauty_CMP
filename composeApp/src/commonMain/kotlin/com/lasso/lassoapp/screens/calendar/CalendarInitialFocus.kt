package com.lasso.lassoapp.screens.calendar

import com.lasso.lassoapp.model.Event
import kotlinx.datetime.LocalDate

internal data class CalendarAppointmentFocus(val columnIndex: Int, val startMinutes: Int)

internal fun firstAppointmentFocus(
    events: List<Event>,
    dates: List<LocalDate>,
    employeeIds: List<Int>,
    viewMode: CalendarViewMode,
): CalendarAppointmentFocus? {
    fun columnIndex(event: Event): Int = if (viewMode == CalendarViewMode.ThreeDays) {
        dates.indexOf(event.start.date)
    } else {
        employeeIds.indexOf(event.employeeId)
    }

    val firstAppointment = events
        .filter { event ->
            event.appointmentId != null && event.calendarBlockId == null &&
                event.start.date in dates &&
                (viewMode == CalendarViewMode.ThreeDays || event.employeeId in employeeIds)
        }
        // Scan columns from left to right, then choose the earliest appointment in that column.
        .minWithOrNull(compareBy<Event> { columnIndex(it) }.thenBy { it.start })
        ?: return null
    return CalendarAppointmentFocus(columnIndex(firstAppointment), firstAppointment.start.hour * 60 + firstAppointment.start.minute)
}
