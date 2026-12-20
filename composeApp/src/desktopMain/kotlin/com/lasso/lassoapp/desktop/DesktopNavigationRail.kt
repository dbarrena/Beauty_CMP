package com.lasso.lassoapp.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.MoreHoriz
import com.lasso.lassoapp.ui.theme.LassoGray
import androidx.compose.material3.Icon
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.lasso.lassoapp.ui.theme.LassoPrimary
import lassoapp.composeapp.generated.resources.Res
import lassoapp.composeapp.generated.resources.lasso_icon_minimal
import lassoapp.composeapp.generated.resources.shopping_cart_icon
import lassoapp.composeapp.generated.resources.sales_icon
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.imageResource

internal enum class DesktopDestination(val label: String) {
    Calendar("Calendario"),
    PointOfSale("Punto de Venta"),
    Sales("Ventas"),
    More("Más"),
    Subscription("Suscripción"),
}

/** Persistent application navigation, independent of the calendar's month and team sidebar. */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun DesktopNavigationRail(
    selected: DesktopDestination,
    canViewSales: Boolean,
    onSelect: (DesktopDestination) -> Unit,
) {
    Column(
        Modifier.width(64.dp).fillMaxHeight().background(Color(0xFFEEF0F2)).padding(vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DesktopDestination.entries.filter {
            it != DesktopDestination.Sales || canViewSales
        }.forEach { destination ->
            if (destination == DesktopDestination.Subscription) {
                Spacer(Modifier.weight(1f))
            }
            val active = selected == destination
            TooltipBox(
                positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                tooltip = { PlainTooltip { Text(destination.label) } },
                state = rememberTooltipState(),
            ) {
                Box(
                    Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
                        .background(if (active) LassoPrimary.copy(alpha = .12f) else Color.Transparent)
                        .selectable(selected = active, role = Role.Tab, onClick = { onSelect(destination) }),
                    contentAlignment = Alignment.Center,
                ) {
                    val tint = if (active) LassoPrimary else LassoGray
                    when (destination) {
                        DesktopDestination.Calendar -> Icon(Icons.Default.CalendarMonth, destination.label,
                            tint = tint, modifier = Modifier.size(24.dp))
                        DesktopDestination.PointOfSale -> Icon(painterResource(Res.drawable.shopping_cart_icon), destination.label,
                            tint = tint, modifier = Modifier.size(24.dp))
                        DesktopDestination.Sales -> Icon(painterResource(Res.drawable.sales_icon), destination.label,
                            tint = tint, modifier = Modifier.size(24.dp))
                        DesktopDestination.More -> Icon(Icons.Default.MoreHoriz, destination.label,
                            tint = tint, modifier = Modifier.size(24.dp))
                        DesktopDestination.Subscription -> Icon(
                            // The existing logo has generous transparent margins; use just the double-S mark.
                            BitmapPainter(imageResource(Res.drawable.lasso_icon_minimal),
                                srcOffset = IntOffset(650, 850), srcSize = IntSize(1500, 1100),
                                filterQuality = FilterQuality.Medium),
                            destination.label, tint = tint, modifier = Modifier.size(24.dp))
                    }
                }
            }
        }
    }
}
