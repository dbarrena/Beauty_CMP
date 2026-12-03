package com.lasso.lassoapp.screens.clients

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lasso.lassoapp.data.remote.LassoApi
import com.lasso.lassoapp.model.Client
import com.lasso.lassoapp.screens.clients.dialog.ClientDialog
import com.lasso.lassoapp.screens.clients.search_client_dialog.SearchClientDialog
import com.lasso.lassoapp.screens.utils.AdaptiveActionRow
import com.lasso.lassoapp.screens.utils.labelWidth
import com.lasso.lassoapp.ui.theme.LassoPrimary
import com.lasso.lassoapp.ui.theme.LassoSurfaceVariant
import com.lasso.lassoapp.ui.theme.LassoTextMuted
import com.lasso.lassoapp.utils.buildWhatsAppUrl
import kotlinx.coroutines.launch
import lassoapp.composeapp.generated.resources.Res
import lassoapp.composeapp.generated.resources.whatsapp_icon
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.koinInject

private val WhatsAppGreen = Color(0xFF25D366)

@Composable
fun ClientSelectorField(
    selectedClient: Client?,
    enabled: Boolean,
    onClientSelected: (Client) -> Unit,
    onClientRemoved: () -> Unit,
    onClientCreated: (Client) -> Unit = onClientSelected,
    label: String = "Cliente (opcional)",
    showWhatsAppAction: Boolean = false,
    onEditClient: ((Client) -> Unit)? = null,
    whatsAppMessage: String? = null,
    selectedClientId: Int? = selectedClient?.id,
    selectedClientName: String? = selectedClient?.name,
    labelModifier: Modifier = Modifier,
) {
    val api = koinInject<LassoApi>()
    val scope = rememberCoroutineScope()
    val selector = remember { ClientSelectorState(api) }
    var showSearch by remember { mutableStateOf(false) }
    var showCreate by remember { mutableStateOf(false) }
    val onCreated by rememberUpdatedState(onClientCreated)
    val onSelected by rememberUpdatedState(onClientSelected)

    // Appointments can supply an existing client's ID before its full details are available.
    LaunchedEffect(selectedClientId, selectedClient == null) {
        if (selectedClientId != null && selectedClient == null) {
            selector.loadClients()
            selector.clients.firstOrNull { it.id == selectedClientId }?.let(onSelected)
        }
    }

    if (showSearch) {
        SearchClientDialog(
            clients = selector.clients,
            isLoading = selector.isLoading,
            error = selector.loadError,
            onRetry = { scope.launch { selector.loadClients() } },
            onDismiss = { showSearch = false },
            onClientSelected = onClientSelected,
            onNewClient = { selector.clearSaveError(); showCreate = true },
        )
    }
    if (showCreate) {
        ClientDialog(
            client = null,
            isLoading = selector.isSaving,
            error = selector.saveError,
            onDismiss = { if (!selector.isSaving) showCreate = false },
            onSave = { request ->
                scope.launch {
                    val client = selector.createClient(request)
                    if (client != null) {
                        showCreate = false
                        onCreated(client)
                    }
                }
            },
        )
    }
    val uriHandler = LocalUriHandler.current
    ClientSelectorLabel(label, labelModifier)
    if (selectedClientId != null) {
        val whatsAppUrl =
            selectedClient?.phone
                ?.takeIf { showWhatsAppAction }
                ?.let { buildWhatsAppUrl(phone = it, message = whatsAppMessage ?: "Hola ${selectedClient.name}") }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = {
                    showSearch = true
                    scope.launch { selector.loadClients() }
                },
                enabled = enabled,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                shape = RoundedCornerShape(24.dp),
                color = LassoPrimary,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = selectedClientName ?: "Cliente",
                        color = Color.White,
                        fontWeight = FontWeight.Medium,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (onEditClient != null && selectedClient != null) {
                        IconButton(
                            onClick = { onEditClient(selectedClient) },
                            enabled = enabled,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = "Editar cliente",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    IconButton(
                        onClick = onClientRemoved,
                        enabled = enabled,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Quitar cliente",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            if (whatsAppUrl != null) {
                OutlinedButton(
                    onClick = { uriHandler.openUri(whatsAppUrl) },
                    enabled = enabled,
                    modifier = Modifier.size(48.dp),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, WhatsAppGreen),
                    contentPadding = PaddingValues(0.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = WhatsAppGreen),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.whatsapp_icon),
                        contentDescription = "Abrir WhatsApp",
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
        return
    }

    val searchStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp)
    val buttonStyle = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp)
    AdaptiveActionRow(
        minFieldWidth = labelWidth("Buscar...", searchStyle) + 54.dp,
        secondMinFieldWidth = labelWidth("Nuevo", buttonStyle) + 24.dp,
        first = { fieldModifier ->
            Surface(
                onClick = {
                    showSearch = true
                    scope.launch { selector.loadClients() }
                },
                enabled = enabled,
                modifier = fieldModifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(24.dp),
                color = LassoSurfaceVariant,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = null,
                        tint = LassoTextMuted,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        "Buscar...",
                        color = LassoTextMuted,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        },
        second = { fieldModifier ->
            Button(
                onClick = { selector.clearSaveError(); showCreate = true },
                enabled = enabled,
                modifier = fieldModifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(containerColor = LassoPrimary),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text("Nuevo", fontSize = 14.sp)
            }
        },
    )
}

@Composable
private fun ClientSelectorLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = com.lasso.lassoapp.ui.theme.LassoTextPrimary,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        modifier = modifier.padding(bottom = 4.dp),
    )
}
