package com.lasso.lassoapp.desktop.subscription

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.lasso.lassoapp.data.remote.endpoints.SalesUsage
import com.lasso.lassoapp.ui.theme.*
import io.ktor.client.HttpClient
import kotlinx.coroutines.CancellationException
import org.koin.compose.koinInject

@Composable
internal fun DesktopTrialNoticeRoute(onDismiss: () -> Unit, onPremium: () -> Unit) {
    val client = koinInject<HttpClient>()
    val api = remember(client) { KtorDesktopBillingApi(client) }
    DesktopTrialNotice(api, onDismiss, onPremium)
}

@Composable
internal fun DesktopTrialNotice(api: DesktopBillingApi, onDismiss: () -> Unit, onPremium: () -> Unit) {
    var usage by remember(api) { mutableStateOf<SalesUsage?>(null) }
    LaunchedEffect(api) {
        try {
            usage = api.usage()
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            // An unavailable usage service must not interrupt startup or guess the user's plan.
        }
    }
    usage?.takeIf { it.limit != null }?.let {
        DesktopTrialNoticeDialog(it, onDismiss, onPremium)
    }
}

@Composable
internal fun DesktopTrialNoticeDialog(usage: SalesUsage, onDismiss: () -> Unit, onPremium: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(modifier = Modifier.width(360.dp).heightIn(max = 600.dp),
            shape = RoundedCornerShape(22.dp), color = Color.White, shadowElevation = 12.dp) {
            Box {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(12.dp))
                    Surface(shape = CircleShape, color = LassoSecondary, shadowElevation = 4.dp) {
                        Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.WarningAmber, null, tint = Color.White, modifier = Modifier.size(34.dp))
                        }
                    }
                    Text("¡Atención!", fontSize = 22.sp, fontWeight = FontWeight.Bold,
                        color = LassoTextPrimary, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
                    Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFFFFFAEA)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("SOLO TE QUEDAN", fontWeight = FontWeight.Bold, color = LassoTextPrimary, fontSize = 16.sp)
                            Text("${(usage.remaining ?: ((usage.limit ?: 0) - usage.used)).coerceAtLeast(0)}",
                                color = LassoSecondary, fontWeight = FontWeight.ExtraBold, fontSize = 44.sp, lineHeight = 52.sp)
                            Text("VENTAS", color = LassoTextPrimary, fontSize = 16.sp)
                            Text("de tu plan Trial gratuito", color = LassoTextMuted, fontSize = 12.sp,
                                modifier = Modifier.padding(top = 8.dp))
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFFEFFBF8),
                        border = BorderStroke(1.dp, LassoPrimary.copy(alpha = .35f))) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                DesktopPremiumIcon(LassoPrimary, Modifier.size(20.dp))
                                Text("Actualiza a Premium", color = LassoTextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            }
                            Text("Obtén ventas ilimitadas, soporte técnico\n24/7 y más beneficios", textAlign = TextAlign.Center,
                                color = LassoTextMuted, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(vertical = 8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("$200", color = LassoPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                                Text("/mes", color = LassoTextMuted, fontSize = 12.sp)
                            }
                        }
                    }
                    Button(onClick = onPremium, modifier = Modifier.fillMaxWidth().padding(top = 20.dp).height(44.dp),
                        shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = LassoPrimary, contentColor = Color.White)) {
                        Text("Ver Plan Premium", fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                        Text("Continuar con Trial", color = LassoTextMuted, fontSize = 12.sp)
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.TopEnd).size(40.dp)) {
                    Icon(Icons.Outlined.Close, "Cerrar aviso Trial", tint = LassoTextMuted, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
