package com.lasso.lassoapp.screens.calendar.dialog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lasso.lassoapp.model.*
import com.lasso.lassoapp.screens.utils.toLocalDateString
import com.lasso.lassoapp.ui.theme.*
import com.lasso.lassoapp.utils.formatCurrency

@Composable
internal fun AppointmentPendingSales(
    sales: List<SaleApiResponse>,
    enabled: Boolean,
    onSaleClick: (SaleApiResponse) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color,
) {
    Surface(
        modifier = modifier.fillMaxWidth().testTag("appointment-pending-sales"),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, LassoPrimary),
        color = containerColor,
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth()
                    .background(LassoPrimary.copy(alpha = .08f))
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(48.dp)
                        .background(LassoPrimary.copy(alpha = .14f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Payments, contentDescription = null, tint = LassoPrimary)
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        "Ventas pendientes",
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = LassoTextPrimary,
                    )
                    Text(
                        "Registra abonos de pago a las ventas pendientes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LassoGray,
                    )
                }
            }
            sales.forEach { sale ->
                HorizontalDivider(color = LassoDivider)
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .clickable(enabled = enabled, onClickLabel = "Agregar pago a venta del ${sale.createdAt.toLocalDateString()}") { onSaleClick(sale) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(sale.createdAt.toLocalDateString(), fontWeight = FontWeight.Bold, color = LassoTextPrimary)
                        Surface(color = LassoSecondaryLight, shape = RoundedCornerShape(4.dp)) {
                            Text(if (sale.paidAmount > 0) "Pago parcial" else "Sin pagos",
                                fontSize = 12.sp, color = Color(0xFF805400),
                                modifier = Modifier.padding(horizontal = 5.dp))
                        }
                        Text(sale.saleDetails.joinToString(", ") {
                            it.service?.name ?: it.product?.name ?: "${if (it.itemType == "service") "Servicio" else "Producto"} #${it.itemId}"
                        }, fontSize = 13.sp, color = LassoTextPrimary)
                        Text("Total ${sale.netAmount.formatCurrency(true)} · Pagado ${sale.paidAmount.formatCurrency(true)}",
                            fontSize = 12.sp, color = LassoGray)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(sale.pendingAmount.formatCurrency(true), color = LassoPrimaryDark, fontWeight = FontWeight.Bold)
                        Text("Pendiente", fontSize = 12.sp, color = LassoGray)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null,
                        tint = LassoGray, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
