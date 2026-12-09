package com.lasso.lassoapp.model

import com.lasso.lassoapp.utils.parseCurrency
import kotlin.math.roundToLong

/** Prefer server balances, retaining compatibility with older sale responses. */
val SaleApiResponse.netAmount: Double
    get() = netTotal?.parseCurrency() ?: (total.parseCurrency() - (discountAmount?.parseCurrency() ?: 0.0))

val SaleApiResponse.paidAmount: Double
    get() = paidTotal?.parseCurrency() ?: payments.sumOf { it.total.parseCurrency() }

val SaleApiResponse.pendingAmount: Double
    get() = ((balanceDue?.parseCurrency() ?: (netAmount - paidAmount)) * 100)
        .roundToLong().coerceAtLeast(0) / 100.0

fun CalendarAppointment.withUpdatedSale(sale: SaleApiResponse): CalendarAppointment = copy(
    pendingSales = pendingSales.mapNotNull {
        if (it.id != sale.id) it else sale.takeIf { updated -> updated.pendingAmount > 0 }
    }
)
