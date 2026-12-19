package com.lasso.lassoapp.screens.clients.dialog

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lasso.lassoapp.model.SavedAppointment
import com.lasso.lassoapp.screens.calendar.dialog.formatAppointmentTime
import com.lasso.lassoapp.screens.sales.v2.transaction_card.OutlinedActionButton
import com.lasso.lassoapp.screens.utils.formatDdMmYyyy
import com.lasso.lassoapp.screens.utils.toEpochMillisToLocalDateTime
import com.lasso.lassoapp.ui.theme.LassoPrimary
import com.lasso.lassoapp.ui.theme.LassoTertiary
import lassoapp.composeapp.generated.resources.Res
import lassoapp.composeapp.generated.resources.edit_icon
import lassoapp.composeapp.generated.resources.trash_icon
import org.jetbrains.compose.resources.painterResource

@Composable
internal fun ClientHistoryAppointmentCard(
    appointment: SavedAppointment,
    enabled: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val start = appointment.startsAt.toEpochMillisToLocalDateTime()
    val end = appointment.endsAt.toEpochMillisToLocalDateTime()
    val startTime = formatAppointmentTime(start.hour * 60 + start.minute)
    val endTime = formatAppointmentTime(end.hour * 60 + end.minute)
    val detailColor = MaterialTheme.colorScheme.onSurfaceVariant
    val primary = MaterialTheme.colorScheme.primary

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.AccessTime, contentDescription = null, Modifier.size(16.dp), tint = detailColor)
                Text(
                    "${start.date.formatDdMmYyyy()} · $startTime – $endTime",
                    style = MaterialTheme.typography.bodySmall,
                    color = detailColor,
                )
            }
            appointment.employees?.let { employee ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Person, contentDescription = null, Modifier.size(16.dp), tint = detailColor)
                    Text(employee.name, style = MaterialTheme.typography.bodySmall, color = detailColor)
                }
            }
            Text(
                appointment.services.joinToString(", ") { it.name }.ifBlank { "Cita" },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            appointment.notes?.trim()?.takeIf(String::isNotEmpty)?.let { notes ->
                Text(
                    notes,
                    modifier = Modifier.fillMaxWidth()
                        .background(LassoPrimary, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    color = Color.White,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedActionButton(
                    text = "Editar",
                    icon = { Image(painterResource(Res.drawable.edit_icon), null, Modifier.size(16.dp)) },
                    borderColor = primary,
                    contentColor = primary,
                    onClick = onEdit,
                    modifier = Modifier.weight(1f),
                    enabled = enabled,
                )
                OutlinedActionButton(
                    text = "Eliminar",
                    icon = { Image(painterResource(Res.drawable.trash_icon), null, Modifier.size(16.dp)) },
                    borderColor = LassoTertiary,
                    contentColor = LassoTertiary,
                    onClick = onDelete,
                    modifier = Modifier.weight(1f),
                    enabled = enabled,
                )
            }
        }
    }
}
