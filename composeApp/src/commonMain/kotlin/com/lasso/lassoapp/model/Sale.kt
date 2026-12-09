package com.lasso.lassoapp.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Sale(
    val id: Int? = null,
    @SerialName("client_id") val clientId: Int? = null,
    @SerialName("partner_id") val partnerId: Int? = null,
    @SerialName("sale_details") val saleDetails: List<SaleDetail>,
    @SerialName("payments") val payments: List<Payment>,
    @SerialName("discount_amount") val discountAmount: Double? = null
)

@Serializable
data class SaleDetail(
    val id: Int? = null,
    @SerialName("item_id") val itemId: Int,
    @SerialName("item_type") val itemType: String,
    val quantity: Int,
    val price: Double,
    @SerialName("employee_id") val employeeId: Int? = null,
)

@Serializable
data class SaleApiResponse(
    val id: Int,
    val total: String,
    @SerialName("discount_amount") val discountAmount: String? = null,
    val formattedDate: String? = null,
    @SerialName("client_id") val clientId: Int? = null,
    @SerialName("client_name") val clientName: String? = null,
    @SerialName("partner_id") val partnerId: Int,
    @SerialName("created_at") val createdAt: Long,
    @SerialName("updated_at") val updatedAt: Long?,
    @SerialName("sale_details") val saleDetails: List<SaleDetailApiResponse>,
    @SerialName("payments") val payments: List<PaymentApiResponse>,
    @SerialName("net_total") val netTotal: String? = null,
    @SerialName("paid_total") val paidTotal: String? = null,
    @SerialName("balance_due") val balanceDue: String? = null,
    @SerialName("is_paid") val isPaid: Boolean? = null,
)

@Serializable
data class SaleDetailApiResponse(
    val id: Int,
    @SerialName("sale_id") val saleId: Int,
    @SerialName("item_type") val itemType: String,
    @SerialName("item_id") val itemId: Int,
    val quantity: Int,
    val price: String,
    @SerialName("created_at") val createdAt: Long,
    @SerialName("updated_at") val updatedAt: Long?,
    val product: Product? = null,
    val service: Service? = null,
    @SerialName("employee_id") val employeeId: Int? = null,
    @SerialName("employee_name") val employeeName: String? = null,
)

@Serializable
data class SaleDetailEditApiRequest(
    val id: Int,
    val quantity: Int,
    val price: Double,
)

@Serializable
data class SaleEditDateApiRequest(
    @SerialName("created_at") val createdAt: Long,
    val saleId: Int
)

@Serializable
data class SaleEditApiRequest(
    @SerialName("created_at") val createdAt: Long,
    @SerialName("client_id") val clientId: Int?,
    @SerialName("employee_id") val employeeId: Int? = null,
)

@Serializable
data class SalePaymentsEditApiRequest(val payments: List<Payment>)

@Serializable
data class SalePaymentsAddApiRequest(val payments: List<Payment>)
