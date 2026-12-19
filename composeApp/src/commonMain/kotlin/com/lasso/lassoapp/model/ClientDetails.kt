package com.lasso.lassoapp.model

import com.lasso.lassoapp.utils.formatCurrency
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ClientDetails(
    val client: Client,
    val appointments: List<SavedAppointment>,
    val sales: List<ClientHistorySale>,
    @SerialName("can_view_sales") val canViewSales: Boolean,
)

@Serializable
data class ClientHistorySale(
    val id: Int,
    @SerialName("client_id") val clientId: Int? = null,
    @SerialName("client_name") val clientName: String? = null,
    @SerialName("partner_id") val partnerId: Int,
    @SerialName("created_at") val createdAt: Long? = null,
    @SerialName("updated_at") val updatedAt: Long? = null,
    val total: String,
    @SerialName("discount_amount") val discountAmount: String,
    @SerialName("net_total") val netTotal: String,
    @SerialName("paid_total") val paidTotal: String,
    @SerialName("balance_due") val balanceDue: String,
    @SerialName("is_paid") val isPaid: Boolean,
    @SerialName("has_pending_payments") val hasPendingPayments: Boolean,
    @SerialName("sale_details") val saleDetails: List<ClientHistorySaleItem>,
    val payments: List<PaymentApiResponse>,
)

internal fun ClientHistorySale.withUpdatedPayments(sale: SaleApiResponse): ClientHistorySale = copy(
    netTotal = sale.netTotal ?: netTotal,
    paidTotal = sale.paidTotal ?: sale.paidAmount.formatCurrency(includeSymbol = true),
    balanceDue = sale.balanceDue ?: sale.pendingAmount.formatCurrency(includeSymbol = true),
    isPaid = sale.pendingAmount == 0.0,
    hasPendingPayments = sale.pendingAmount > 0,
    payments = sale.payments,
)

@Serializable
data class ClientHistorySaleItem(
    val id: Int,
    @SerialName("sale_id") val saleId: Int,
    @SerialName("item_type") val itemType: String,
    @SerialName("item_id") val itemId: Int,
    val quantity: Int,
    val price: String,
    @SerialName("created_at") val createdAt: Long? = null,
    @SerialName("updated_at") val updatedAt: Long? = null,
    @SerialName("employee_id") val employeeId: Int? = null,
    @SerialName("employee_name") val employeeName: String? = null,
    val product: Product? = null,
    val service: Service? = null,
)
