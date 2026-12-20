package com.lasso.lassoapp.screens.utils

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lasso.lassoapp.ui.theme.LassoDivider
import com.lasso.lassoapp.ui.theme.LassoSecondaryLight
import com.lasso.lassoapp.ui.theme.LassoSurface
import com.lasso.lassoapp.ui.theme.LassoTextPrimary
import com.lasso.lassoapp.utils.atEndOfMonth
import com.lasso.lassoapp.utils.atStartOfMonth
import com.lasso.lassoapp.utils.toEpochMilliseconds
import com.lasso.lassoapp.utils.toLocalDate
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/** Initial dates and confirmed dates use midnight UTC, matching the Sales and report filters. */
@Composable
fun CalendarDateRangeDialog(
    onDismiss: () -> Unit,
    onConfirm: (startMillis: Long, endMillis: Long) -> Unit,
    initialStartMillis: Long? = null,
    initialEndMillis: Long? = null,
) {
    val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    val initialStart = initialStartMillis?.toLocalDate() ?: today.atStartOfMonth()
    val initialEnd = initialEndMillis?.toLocalDate()
        ?: if (initialStartMillis == null) today.atEndOfMonth() else initialStart
    var startMillis by rememberSaveable(initialStartMillis, initialEndMillis) {
        mutableStateOf(initialStart.toEpochMilliseconds())
    }
    var endMillis by rememberSaveable(initialStartMillis, initialEndMillis) {
        mutableStateOf(initialEnd.takeIf { it >= initialStart }?.toEpochMilliseconds())
    }
    val start = startMillis.toLocalDate()
    val end = endMillis?.toLocalDate()
    val firstYear = minOf(1900, initialStart.year)
    val lastYear = maxOf(2100, initialStart.year, initialEnd.year)
    val firstMonth = LocalDate(firstYear, 1, 1)
    val months = rememberLazyListState(
        initialFirstVisibleItemIndex = (initialStart.year - firstYear) * 12 + initialStart.monthNumber - 1,
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = LassoSurface),
            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(0.84f),
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                Text(
                    text = formatPickerDateRange(start, end),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 18.dp)
                        .semantics {
                            heading()
                            liveRegion = LiveRegionMode.Polite
                        },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    textAlign = TextAlign.Center,
                    color = LassoTextPrimary,
                )
                HorizontalDivider(color = LassoDivider)
                Spacer(Modifier.height(12.dp))
                CalendarPickerWeekdays()
                LazyColumn(
                    state = months,
                    modifier = Modifier.weight(1f, fill = false).heightIn(max = 370.dp),
                ) {
                    items((lastYear - firstYear + 1) * 12) { monthIndex ->
                        val month = firstMonth.plus(monthIndex, DateTimeUnit.MONTH)
                        CalendarRangeMonth(month, today, start, end) { date ->
                            if (end != null || date < start) {
                                startMillis = date.toEpochMilliseconds()
                                endMillis = null
                            } else {
                                endMillis = date.toEpochMilliseconds()
                            }
                        }
                    }
                }
                HorizontalDivider(color = LassoDivider)
                Spacer(Modifier.height(12.dp))
                CalendarPickerActions(
                    onDismiss = onDismiss,
                    onConfirm = { endMillis?.let { onConfirm(startMillis, it) } },
                    canConfirm = end != null,
                )
            }
        }
    }
}

@Composable
private fun CalendarRangeMonth(
    month: LocalDate,
    today: LocalDate,
    start: LocalDate,
    end: LocalDate?,
    onDateClick: (LocalDate) -> Unit,
) {
    val offset = (month.dayOfWeek.ordinal + 1) % 7
    val lastDate = month.atEndOfMonth()
    val daysInMonth = lastDate.dayOfMonth
    val weekCount = (offset + daysInMonth + 6) / 7
    val selectedDays = end?.let {
        val first = maxOf(start, month)
        val last = minOf(it, lastDate)
        if (first <= last) first.dayOfMonth..last.dayOfMonth else null
    }
    val startDay = start.takeIf { it in month..lastDate }?.dayOfMonth
    val endDay = end?.takeIf { it in month..lastDate }?.dayOfMonth

    Column(Modifier.fillMaxWidth()) {
        CalendarPickerMonthTitle(month, Modifier.fillMaxWidth().padding(vertical = 12.dp))
        repeat(weekCount) { week ->
            val firstDayOfWeek = week * 7 - offset + 1
            val weekModifier = if (selectedDays != null && start != end) {
                val first = maxOf(firstDayOfWeek, selectedDays.first)
                val last = minOf(firstDayOfWeek + 6, selectedDays.last)
                if (first <= last) {
                    Modifier.rangeBand(
                        startColumn = first - firstDayOfWeek + if (first == startDay) 0.5f else 0f,
                        endColumn = last - firstDayOfWeek + if (last == endDay) 0.5f else 1f,
                    )
                } else {
                    Modifier
                }
            } else {
                Modifier
            }
            Row(weekModifier.fillMaxWidth().height(38.dp)) {
                repeat(7) { weekday ->
                    val day = firstDayOfWeek + weekday
                    val cellModifier = Modifier.weight(1f)
                    if (day in 1..daysInMonth) {
                        val date = LocalDate(month.year, month.month, day)
                        val isStart = date == start
                        val isEnd = date == end
                        val isInRange = selectedDays != null && day in selectedDays
                        CalendarPickerDay(
                            date = date,
                            isToday = date == today,
                            isSelected = isStart || isEnd,
                            onClick = { onDateClick(date) },
                            modifier = cellModifier,
                            isInRange = isInRange,
                            selectionLabel = when {
                                isStart && isEnd -> "Inicio y fin"
                                isStart -> "Inicio"
                                isEnd -> "Fin"
                                isInRange -> "Dentro del rango"
                                else -> null
                            },
                        )
                    } else {
                        Spacer(cellModifier)
                    }
                }
            }
        }
    }
}

private fun Modifier.rangeBand(startColumn: Float, endColumn: Float): Modifier = drawBehind {
    val columnWidth = size.width / 7
    val leftColumn = if (layoutDirection == LayoutDirection.Ltr) startColumn else 7 - endColumn
    val bandHeight = size.height * 0.82f
    drawRoundRect(
        color = LassoSecondaryLight.copy(alpha = 0.5f),
        topLeft = Offset(leftColumn * columnWidth, (size.height - bandHeight) / 2),
        size = Size((endColumn - startColumn) * columnWidth, bandHeight),
        cornerRadius = CornerRadius(10.dp.toPx()),
    )
}
