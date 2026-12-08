package com.lasso.lassoapp.screens.clients.inactive

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

enum class InactivityUnit(val label: String, val dateUnit: DateTimeUnit.DateBased) {
    Days("Días", DateTimeUnit.DAY),
    Weeks("Semanas", DateTimeUnit.WEEK),
    Months("Meses", DateTimeUnit.MONTH),
}

data class InactivityPeriod(val amount: Int, val unit: InactivityUnit) {
    val description: String get() {
        val noun = when (unit) {
            InactivityUnit.Days -> if (amount == 1) "día" else "días"
            InactivityUnit.Weeks -> if (amount == 1) "semana" else "semanas"
            InactivityUnit.Months -> if (amount == 1) "mes" else "meses"
        }
        return "$amount $noun"
    }
}

enum class InactiveClientsFilter(val label: String, val period: InactivityPeriod?) {
    Week("1 semana", InactivityPeriod(1, InactivityUnit.Weeks)),
    Month("1 mes", InactivityPeriod(1, InactivityUnit.Months)),
    Year("1 año", InactivityPeriod(12, InactivityUnit.Months)),
    Custom("Personalizado", null),
}

data class InactivityRange(val startEpoch: Long, val endEpoch: Long)

/** Rolling calendar periods: e.g. March 31 minus one month clamps to February's last day. */
fun inactivityRange(period: InactivityPeriod, now: Instant, timeZone: TimeZone): InactivityRange? {
    if (period.amount <= 0) return null
    return runCatching {
        val localNow = now.toLocalDateTime(timeZone)
        val startDate = localNow.date.minus(period.amount, period.unit.dateUnit)
        val start = LocalDateTime(startDate, localNow.time).toInstant(timeZone).toEpochMilliseconds()
        InactivityRange(start, now.toEpochMilliseconds()).takeIf { it.startEpoch >= 0 && it.startEpoch < it.endEpoch }
    }.getOrNull()
}
