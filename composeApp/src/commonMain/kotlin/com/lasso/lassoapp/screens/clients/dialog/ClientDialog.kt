package com.lasso.lassoapp.screens.clients.dialog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.lasso.lassoapp.data.remote.LassoApi
import com.lasso.lassoapp.model.Client
import com.lasso.lassoapp.model.ClientDetails
import com.lasso.lassoapp.model.ClientWriteRequest
import com.lasso.lassoapp.model.SaleApiResponse
import com.lasso.lassoapp.model.SavedAppointment
import com.lasso.lassoapp.model.withUpdatedPayments
import com.lasso.lassoapp.screens.configuration.ConfigurationTile
import com.lasso.lassoapp.screens.utils.DestructiveConfirmationDialog
import com.lasso.lassoapp.screens.utils.DestructiveIconButton
import com.lasso.lassoapp.screens.utils.rememberLoadingShimmer
import com.lasso.lassoapp.ui.theme.LassoOutlineHairline
import com.lasso.lassoapp.ui.theme.LassoPrimary
import com.lasso.lassoapp.ui.theme.LassoSecondary
import com.lasso.lassoapp.ui.theme.LassoSurfaceVariant
import com.lasso.lassoapp.ui.theme.LassoTextMuted
import com.lasso.lassoapp.ui.theme.LassoTextPrimary
import kotlinx.coroutines.CancellationException
import org.koin.compose.koinInject
import kotlin.time.Clock

@Composable
fun ClientDialog(
    client: Client?,
    isLoading: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onSave: (ClientWriteRequest) -> Unit,
    onDisable: (() -> Unit)? = null,
    isDisabling: Boolean = false,
    onAppointmentChanged: (Int) -> Unit = {},
    onSalePaymentsUpdated: (SaleApiResponse) -> Unit = {},
) {
    var name by remember(client?.id) { mutableStateOf(client?.name.orEmpty()) }
    var phone by remember(client?.id) { mutableStateOf(client?.phone.orEmpty()) }
    var email by remember(client?.id) { mutableStateOf(client?.email.orEmpty()) }
    var notes by remember(client?.id) { mutableStateOf(client?.notes.orEmpty()) }
    var confirmDisable by remember(client?.id) { mutableStateOf(false) }
    val isValid = name.isNotBlank() && name.length <= 255 && phone.length <= 20 && email.length <= 255
    val isBusy = isLoading || isDisabling

    Dialog(onDismissRequest = { if (!isBusy) onDismiss() }) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = if (client == null) 0.dp else 24.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                Text(
                    text = if (client == null) "Nuevo cliente" else "Editar cliente",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = LassoTextPrimary,
                    ),
                    modifier = Modifier.padding(bottom = 24.dp),
                )
                ClientField(
                    value = name,
                    onValueChange = { if (it.length <= 255) name = it },
                    label = "Nombre",
                    enabled = !isBusy,
                )
                Spacer(modifier = Modifier.height(16.dp))
                ClientField(
                    value = phone,
                    onValueChange = { if (it.length <= 20) phone = it },
                    label = "Teléfono (opcional)",
                    enabled = !isBusy,
                    keyboardType = KeyboardType.Phone,
                )
                Spacer(modifier = Modifier.height(16.dp))
                ClientField(
                    value = email,
                    onValueChange = { if (it.length <= 255) email = it },
                    label = "Email (opcional)",
                    enabled = !isBusy,
                    keyboardType = KeyboardType.Email,
                )
                Spacer(modifier = Modifier.height(16.dp))
                ClientField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Notas (opcional)",
                    enabled = !isBusy,
                    singleLine = false,
                )
                error?.let {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                }
                if (client != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    ClientHistoryCards(client.id, onAppointmentChanged, onSalePaymentsUpdated)
                }
                Spacer(modifier = Modifier.height(32.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = {
                            onSave(
                                ClientWriteRequest(
                                    name = name.trim(),
                                    phone = phone.trim().ifBlank { null },
                                    email = email.trim().ifBlank { null },
                                    notes = notes.trim().ifBlank { null },
                                )
                            )
                        },
                        enabled = isValid && !isBusy,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LassoPrimary,
                            contentColor = Color.White,
                        ),
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = Color.White,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text(
                                text = if (client == null) "Registrar" else "Guardar",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp,
                                ),
                            )
                        }
                    }
                    if (client != null && onDisable != null) {
                        DestructiveIconButton(
                            onClick = { confirmDisable = true },
                            contentDescription = "Desactivar cliente",
                            enabled = !isBusy,
                            isLoading = isDisabling,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = onDismiss,
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text(
                        text = "Cancelar",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = LassoTextMuted,
                            fontSize = 16.sp,
                        ),
                    )
                }
                }

                if (!isBusy) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 12.dp, y = (-12).dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cerrar",
                            tint = LassoTextMuted.copy(alpha = 0.7f),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }
    }

    if (confirmDisable && client != null && onDisable != null) {
        DestructiveConfirmationDialog(
            title = "Desactivar cliente",
            message = "¿Quieres desactivar a ${client.name}? Se conservarán sus citas y ventas.",
            confirmLabel = "Desactivar",
            onDismiss = { confirmDisable = false },
            onConfirm = {
                confirmDisable = false
                onDisable()
            },
        )
    }
}

@Composable
private fun ClientHistoryCards(
    clientId: Int,
    onAppointmentChanged: (Int) -> Unit,
    onSalePaymentsUpdated: (SaleApiResponse) -> Unit,
) {
    val api = koinInject<LassoApi>()
    var details by remember(clientId, api) { mutableStateOf<Result<ClientDetails>?>(null) }
    var showAppointments by remember(clientId) { mutableStateOf(false) }
    var showSales by remember(clientId) { mutableStateOf(false) }
    LaunchedEffect(clientId, api) {
        details = try {
            Result.success(api.getClientDetails(clientId))
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            Result.failure(exception)
        }
    }

    val loadingBrush = if (details == null) rememberLoadingShimmer() else null
    val border = BorderStroke(1.dp, LassoOutlineHairline)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ConfigurationTile(
            title = "Historial de citas",
            subtitle = "Administra las citas de este cliente",
            icon = Icons.Default.CalendarMonth,
            containerColor = LassoPrimary.copy(alpha = 0.1f),
            iconTint = LassoPrimary,
            onClick = { if (details?.isSuccess == true) showAppointments = true },
            border = border,
            loadingBrush = loadingBrush,
        )
        ConfigurationTile(
            title = "Historial de ventas",
            subtitle = "Administra las ventas de este cliente",
            icon = Icons.Default.ShoppingCart,
            containerColor = LassoSecondary.copy(alpha = 0.1f),
            iconTint = LassoSecondary,
            onClick = { if (details?.isSuccess == true) showSales = true },
            border = border,
            loadingBrush = loadingBrush,
        )
        if (details?.isFailure == true) {
            Text(
                "No se pudo cargar el historial del cliente",
                style = MaterialTheme.typography.bodySmall,
                color = LassoTextMuted,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }

    val loadedDetails = details?.getOrNull()
    if (showAppointments && loadedDetails != null) {
        fun updateHistory(id: Int, updated: SavedAppointment? = null) {
            val remaining = loadedDetails.appointments.filterNot { it.id == id }
            val appointments = if (updated?.clientId == clientId &&
                updated.endsAt <= Clock.System.now().toEpochMilliseconds()
            ) {
                (remaining + updated).sortedWith(compareByDescending(SavedAppointment::startsAt).thenByDescending(SavedAppointment::id))
            } else {
                remaining
            }
            details = Result.success(loadedDetails.copy(appointments = appointments))
            onAppointmentChanged(id)
        }

        ClientAppointmentHistoryDialog(
            client = loadedDetails.client,
            appointments = loadedDetails.appointments,
            api = api,
            onDismiss = { showAppointments = false },
            onUpdated = { updateHistory(it.id, it) },
            onDeleted = { updateHistory(it) },
        )
    }
    if (showSales && loadedDetails != null) {
        ClientSalesHistoryDialog(
            sales = loadedDetails.sales,
            canViewSales = loadedDetails.canViewSales,
            onDismiss = { showSales = false },
            onSaleUpdated = { sale ->
                val current = details?.getOrNull()
                if (current != null && sale.partnerId == current.client.partnerId) {
                    val sales = current.sales.mapNotNull { cached ->
                        when {
                            cached.id != sale.id -> cached
                            sale.clientId == clientId -> cached.withUpdatedPayments(sale)
                            else -> null
                        }
                    }
                    details = Result.success(current.copy(sales = sales))
                    onSalePaymentsUpdated(sale)
                }
            },
        )
    }
}

@Composable
private fun ClientField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    enabled: Boolean,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Medium,
                color = LassoTextPrimary,
                fontSize = 14.sp,
            ),
        )
        Spacer(modifier = Modifier.height(8.dp))
        TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth().heightIn(min = if (singleLine) 56.dp else 110.dp),
            enabled = enabled,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = LassoSurfaceVariant,
                unfocusedContainerColor = LassoSurfaceVariant,
                disabledContainerColor = LassoSurfaceVariant,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                cursorColor = LassoPrimary,
                focusedTextColor = LassoTextPrimary,
                unfocusedTextColor = LassoTextPrimary,
            ),
            shape = RoundedCornerShape(14.dp),
            singleLine = singleLine,
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 16.sp),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        )
    }
}
