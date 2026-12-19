package com.lasso.lassoapp.screens.sales.v2.transaction_card

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lasso.lassoapp.model.ClientHistorySale
import com.lasso.lassoapp.model.PaymentApiResponse
import com.lasso.lassoapp.model.SaleApiResponse
import com.lasso.lassoapp.model.pendingAmount
import com.lasso.lassoapp.screens.sales.PendingSalePaymentBadge
import com.lasso.lassoapp.screens.sales.v2.discountAmountValue
import com.lasso.lassoapp.screens.sales.v2.formatMoney
import com.lasso.lassoapp.screens.sales.v2.netTotalValue
import com.lasso.lassoapp.screens.utils.toSaleCardDateTimeString
import com.lasso.lassoapp.ui.theme.LassoTertiary
import com.lasso.lassoapp.ui.theme.LassoTextPlaceholder
import com.lasso.lassoapp.utils.parseCurrency
import lassoapp.composeapp.generated.resources.Res
import lassoapp.composeapp.generated.resources.edit_icon
import lassoapp.composeapp.generated.resources.trash_icon
import org.jetbrains.compose.resources.painterResource

@Composable
fun SalesTransactionCard(
    sale: SaleApiResponse,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    isAdmin: Boolean,
    onRegisterPayment: (() -> Unit)? = null,
) {
    SalesTransactionCardContent(
        createdAt = sale.createdAt,
        clientName = sale.clientName,
        clientId = sale.clientId,
        employeeName = sale.saleDetails.firstOrNull()?.employeeName,
        itemNames = sale.saleDetails.mapNotNull { it.product?.name ?: it.service?.name },
        payments = sale.payments,
        netTotal = sale.netTotalValue(),
        discount = sale.discountAmountValue(),
        modifier = modifier,
        onEdit = onEdit.takeIf { isAdmin },
        onDelete = onDelete.takeIf { isAdmin },
        balanceDue = sale.pendingAmount,
        onRegisterPayment = onRegisterPayment,
    )
}

@Composable
internal fun SalesTransactionCard(
    sale: ClientHistorySale,
    onRegisterPayment: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SalesTransactionCardContent(
        createdAt = sale.createdAt,
        clientName = sale.clientName,
        clientId = sale.clientId,
        employeeName = sale.saleDetails.firstOrNull()?.employeeName,
        itemNames = sale.saleDetails.mapNotNull { it.product?.name ?: it.service?.name },
        payments = sale.payments,
        netTotal = sale.netTotal.parseCurrency(),
        discount = sale.discountAmount.parseCurrency(),
        modifier = modifier,
        balanceDue = sale.balanceDue.parseCurrency(),
        onRegisterPayment = onRegisterPayment,
    )
}

@Composable
private fun SalesTransactionCardContent(
    createdAt: Long?,
    clientName: String?,
    clientId: Int?,
    employeeName: String?,
    itemNames: List<String>,
    payments: List<PaymentApiResponse>,
    netTotal: Double,
    discount: Double,
    modifier: Modifier,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    balanceDue: Double,
    onRegisterPayment: (() -> Unit)? = null,
) {
    val clientLabel = clientName?.takeIf(String::isNotBlank) ?: clientId?.let { "Cliente #$it" }
    val registerPayment = onRegisterPayment.takeIf { balanceDue > 0 }
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.AccessTime,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = LassoTextPlaceholder,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = createdAt?.toSaleCardDateTimeString() ?: "Sin fecha",
                            style = MaterialTheme.typography.bodySmall,
                            color = LassoTextPlaceholder,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    if (balanceDue > 0) {
                        PendingSalePaymentBadge("Pago parcial - Restante ${formatMoney(balanceDue)}")
                        Spacer(Modifier.height(4.dp))
                    }
                    clientLabel?.let { name ->
                        Text(
                            text = name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                    if (employeeName != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.Person,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = LassoTextPlaceholder,
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = employeeName,
                                style = MaterialTheme.typography.bodySmall,
                                color = LassoTextPlaceholder,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    for (itemName in itemNames) {
                        if (itemName.isBlank()) continue
                        Text(
                            modifier = Modifier.padding(start = 4.dp),
                            text = "• $itemName",
                            style = MaterialTheme.typography.bodySmall,
                            color = LassoTextPlaceholder,
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatMoney(netTotal),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (discount > 0.0) {
                        Text(
                            text = "-${formatMoney(discount)}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    payments.forEach { payment ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = when (payment.paymentType) {
                                    "cash" -> Icons.Outlined.AttachMoney
                                    "transfer" -> Icons.Outlined.Smartphone
                                    "other" -> Icons.Outlined.MoreHoriz
                                    "advance" -> Icons.Outlined.Download
                                    else -> Icons.Outlined.CreditCard
                                },
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = LassoTextPlaceholder,
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = paymentTypeLabel(payment),
                                style = MaterialTheme.typography.labelSmall,
                                color = LassoTextPlaceholder,
                                textAlign = TextAlign.End,
                            )
                        }
                    }
                }
            }

            if (registerPayment != null || (onEdit != null && onDelete != null)) {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(8.dp))
            }
            if (registerPayment != null) {
                OutlinedActionButton(
                    text = "Registrar pago",
                    icon = {
                        Icon(
                            Icons.Outlined.Payments,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    borderColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.primary,
                    onClick = registerPayment,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (onEdit != null && onDelete != null) {
                if (registerPayment != null) Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedActionButton(
                        text = "Editar",
                        icon = {
                            Image(
                                painter = painterResource(Res.drawable.edit_icon),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                contentScale = ContentScale.Fit,
                            )
                        },
                        borderColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.primary,
                        onClick = onEdit,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedActionButton(
                        text = "Eliminar",
                        icon = {
                            Image(
                                painter = painterResource(Res.drawable.trash_icon),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                contentScale = ContentScale.Fit,
                            )
                        },
                        borderColor = LassoTertiary,
                        contentColor = LassoTertiary,
                        onClick = onDelete,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

private fun paymentTypeLabel(payment: PaymentApiResponse): String =
    when (payment.paymentType) {
        "cash" -> "Efectivo"
        "card" -> "Tarjeta"
        "transfer" -> "Transferencia"
        "other" -> "Otro"
        "advance" -> "Anticipo"
        else -> "Tarjeta"
    }
