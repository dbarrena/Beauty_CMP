package com.lasso.lassoapp.desktop.subscription

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lasso.lassoapp.data.remote.endpoints.SalesUsage
import com.lasso.lassoapp.desktop.DesktopLassoLogo
import com.lasso.lassoapp.model.room.Session
import com.lasso.lassoapp.ui.theme.*

@Composable
internal fun DesktopSubscriptionScreen(
    session: Session,
    usage: SalesUsage?,
    status: DesktopBillingStatus?,
    loading: Boolean,
    busy: Boolean,
    error: String?,
    notice: String?,
    onCalendar: () -> Unit,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
    onPremium: () -> Unit,
    onContact: () -> Unit,
) {
    val premium = usage?.limit == null && usage != null
    Box(Modifier.fillMaxSize().background(LassoPageBackground)) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().height(80.dp).background(Color.White).padding(horizontal = 40.dp),
                verticalAlignment = Alignment.CenterVertically) {
                DesktopLassoLogo(Modifier.width(145.dp).height(46.dp))
                Spacer(Modifier.weight(1f))
                var accountOpen by remember { mutableStateOf(false) }
                Box {
                    Surface(onClick = { accountOpen = true }, color = LassoPrimary.copy(alpha = .18f), shape = CircleShape,
                        modifier = Modifier.size(44.dp)) {
                        Box(contentAlignment = Alignment.Center) { Icon(Icons.Outlined.PersonOutline, "Cuenta", tint = LassoPrimaryDark) }
                    }
                    DropdownMenu(accountOpen, onDismissRequest = { accountOpen = false }) {
                        Text(session.employeeName, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), fontWeight = FontWeight.SemiBold)
                        Text(session.partnerName, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp), color = LassoGray)
                        HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        DropdownMenuItem(text = { Text("Calendario") }, onClick = { accountOpen = false; onCalendar() })
                        DropdownMenuItem(text = { Text("Cerrar sesión") }, onClick = { accountOpen = false; onLogout() })
                    }
                }
            }
            HorizontalDivider(color = LassoDivider)
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val narrow = maxWidth < 1050.dp
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(horizontal = if (narrow) 32.dp else 80.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Column(Modifier.widthIn(max = 1120.dp).fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Cuenta", color = LassoGray, fontSize = 14.sp)
                            Text("  /  ", color = LassoTextMuted)
                            Text("Suscripción", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = onRefresh, enabled = !loading && !busy) {
                                Icon(Icons.Outlined.Refresh, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Actualizar")
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("Elige el plan para tu negocio", fontSize = if (narrow) 30.sp else 42.sp,
                            lineHeight = 50.sp, fontWeight = FontWeight.Bold, color = LassoTextPrimary)
                        Spacer(Modifier.height(6.dp))
                        Text("Todo lo que necesitas para seguir creciendo con Lasso.", color = LassoGray, fontSize = if (narrow) 17.sp else 20.sp)
                        Spacer(Modifier.height(28.dp))
                        if (loading) {
                            LinearProgressIndicator(Modifier.fillMaxWidth())
                            Spacer(Modifier.height(16.dp))
                        }
                        if (error != null) {
                            Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp)) {
                                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(error, Modifier.weight(1f), color = MaterialTheme.colorScheme.onErrorContainer)
                                    TextButton(onClick = onRefresh, enabled = !loading && !busy) { Text("Reintentar") }
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                        }
                        if (notice != null) {
                            Text(notice, color = LassoPrimaryDark, modifier = Modifier.padding(bottom = 16.dp))
                        }
                        if (usage != null) {
                            UsageBanner(usage, premium, status, narrow)
                            Spacer(Modifier.height(24.dp))
                        }
                        // Both panels keep their shared baseline; the body scrolls at the minimum desktop height.
                        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                            PlanPanel(false, premium, usage, status, busy, !loading && usage != null,
                                session.isAdmin, narrow, onCalendar, Modifier.weight(.44f).fillMaxHeight())
                            PlanPanel(true, premium, usage, status, busy, !loading && error == null && usage != null && status != null,
                                session.isAdmin, narrow, onPremium, Modifier.weight(.56f).fillMaxHeight())
                        }
                        if (!session.isAdmin) {
                            Text("Solo un administrador puede gestionar la suscripción de tu negocio.",
                                color = LassoGray, modifier = Modifier.padding(top = 16.dp))
                        }
                        Row(Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 8.dp),
                            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.ChatBubbleOutline, null, tint = LassoGray, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(12.dp))
                            Text("¿Tienes dudas?", color = LassoGray, fontSize = 15.sp)
                            TextButton(onClick = onContact) { Text("Contáctanos", color = LassoPrimaryDark, fontWeight = FontWeight.SemiBold) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UsageBanner(usage: SalesUsage, premium: Boolean, status: DesktopBillingStatus?, narrow: Boolean) {
    Surface(color = if (premium) LassoPrimary.copy(alpha = .08f) else Color(0xFFFFF7DF), shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            if (premium) DesktopPremiumIcon(LassoPrimaryDark, Modifier.size(30.dp))
            else Icon(Icons.Outlined.WarningAmber, null, tint = LassoSecondaryDark, modifier = Modifier.size(30.dp))
            Column(Modifier.weight(1f)) {
                Text(if (premium) "Tu plan Premium está activo" else "Te quedan ${usage.remaining ?: 0} ventas de tu prueba gratuita",
                    fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(if (premium) {
                    if (status?.cancelAtPeriodEnd == true) "Tu suscripción se cancelará al finalizar el período actual." else "Sigue creciendo con ventas ilimitadas."
                } else "Has usado ${usage.used} de ${usage.limit} ventas", color = LassoGray, fontSize = 14.sp)
            }
            if (!premium) LinearProgressIndicator(progress = { (usage.used.toFloat() / (usage.limit ?: 1).coerceAtLeast(1)).coerceIn(0f, 1f) },
                modifier = Modifier.width(if (narrow) 160.dp else 300.dp).height(10.dp), color = LassoPrimary,
                trackColor = LassoDivider, drawStopIndicator = {})
        }
    }
}

@Composable
private fun PlanPanel(
    featured: Boolean, premium: Boolean, usage: SalesUsage?, status: DesktopBillingStatus?, busy: Boolean,
    loaded: Boolean, isAdmin: Boolean, compact: Boolean, onAction: () -> Unit, modifier: Modifier,
) {
    val ink = if (featured) Color.White else LassoTextPrimary
    val shape = RoundedCornerShape(22.dp)
    Surface(modifier, shape = shape, color = if (featured) LassoPrimary else Color.White,
        border = if (featured) null else BorderStroke(1.dp, LassoDivider), shadowElevation = if (featured) 3.dp else 0.dp) {
        Column(Modifier.then(if (featured) Modifier.background(Brush.linearGradient(listOf(LassoPrimary, LassoPrimaryDark))) else Modifier)
            .padding(28.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)) {
                Surface(color = if (featured) Color.White.copy(alpha = .16f) else Color(0xFFFFF7DF), shape = RoundedCornerShape(16.dp)) {
                    Box(Modifier.size(if (compact) 44.dp else 56.dp), contentAlignment = Alignment.Center) {
                        if (featured) DesktopPremiumIcon(Color.White, Modifier.size(30.dp))
                        else Icon(Icons.Outlined.Bolt, null, tint = LassoSecondaryDark, modifier = Modifier.size(30.dp))
                    }
                }
                Text(if (featured) "Plan Premium" else "Plan Trial", fontWeight = FontWeight.Bold, fontSize = if (compact) 20.sp else 26.sp, color = ink)
                Spacer(Modifier.weight(1f))
                val current = usage != null && featured == premium
                if (current || featured) Surface(color = if (featured && !current) LassoSecondary else if (featured) Color.White.copy(alpha = .2f) else LassoPrimary.copy(alpha = .18f), shape = CircleShape) {
                    Text(if (current) "TU PLAN ACTUAL" else "RECOMENDADO", fontSize = if (compact) 8.sp else 10.sp, fontWeight = FontWeight.Bold,
                        color = if (featured && current) Color.White else if (featured) LassoTextPrimary else LassoPrimaryDark,
                        modifier = Modifier.padding(horizontal = if (compact) 8.dp else 12.dp, vertical = 6.dp))
                }
            }
            Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 12.dp)) {
                Text(if (featured) "$200" else "Gratis", fontSize = if (compact) 46.sp else 54.sp, lineHeight = 64.sp, fontWeight = FontWeight.Bold,
                    color = if (featured) Color.White else LassoPrimary)
                if (featured) Text("MXN / mes", color = Color.White, fontSize = 17.sp, modifier = Modifier.padding(start = 12.dp, bottom = 9.dp))
            }
            Text(if (featured) "Más posibilidades para tu negocio" else "Para comenzar con lo esencial",
                color = if (featured) Color.White else LassoGray, fontSize = if (compact) 16.sp else 20.sp, lineHeight = 26.sp)
            Spacer(Modifier.height(20.dp))
            val features = if (featured) listOf("Ventas ilimitadas", "Soporte técnico 24/7", "Reportes avanzados", "Respaldo en la nube", "Recordatorios por WhatsApp", "Inventario avanzado")
                else listOf(usage?.limit?.let { "$it ventas totales" } ?: "Ventas limitadas", "Funciones básicas", "30 días de prueba", "Reportes básicos")
            features.forEach { FeatureRow(it, featured, compact) }
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.height(28.dp))
            if (featured) Button(onClick = onAction, enabled = loaded && !busy && isAdmin && (!premium || status?.provider == "stripe"),
                modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = LassoPrimaryDark,
                    disabledContainerColor = Color.White.copy(alpha = .7f), disabledContentColor = LassoPrimaryDark)) {
                if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = LassoPrimaryDark)
                else {
                    Text(if (status?.provider == "stripe") "Administrar suscripción" else if (premium) "Premium activo" else "Obtener Premium", fontWeight = FontWeight.Bold, fontSize = if (compact) 16.sp else 20.sp)
                    Spacer(Modifier.width(12.dp))
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, Modifier.size(22.dp))
                }
            } else OutlinedButton(onClick = onAction, modifier = Modifier.fillMaxWidth().height(52.dp),
                border = BorderStroke(1.dp, LassoPrimary), shape = RoundedCornerShape(18.dp)) {
                Text(if (premium) "Volver al calendario" else "Continuar con Trial", color = LassoPrimaryDark, fontWeight = FontWeight.Bold, fontSize = if (compact) 16.sp else 20.sp)
            }
        }
    }
}

@Composable
private fun FeatureRow(text: String, featured: Boolean, compact: Boolean) {
    Row(Modifier.fillMaxWidth().padding(vertical = if (compact) 5.dp else 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = CircleShape, color = if (featured) Color.White.copy(alpha = .18f) else LassoPrimary.copy(alpha = .12f)) {
            Icon(Icons.Outlined.Check, null, tint = if (featured) Color.White else LassoPrimaryDark,
                modifier = Modifier.size(24.dp).padding(4.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(text, color = if (featured) Color.White else LassoTextPrimary, fontSize = if (compact) 16.sp else 20.sp, lineHeight = 26.sp)
    }
}
