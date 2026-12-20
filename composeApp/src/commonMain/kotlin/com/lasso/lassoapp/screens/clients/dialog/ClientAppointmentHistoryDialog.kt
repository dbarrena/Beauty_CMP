package com.lasso.lassoapp.screens.clients.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lasso.lassoapp.data.remote.LassoApi
import com.lasso.lassoapp.model.Client
import com.lasso.lassoapp.model.SaleApiResponse
import com.lasso.lassoapp.model.SavedAppointment
import com.lasso.lassoapp.screens.utils.CalendarDateRangeDialog
import com.lasso.lassoapp.screens.sales.v2.period_chips.PeriodChipsRow
import com.lasso.lassoapp.screens.utils.DestructiveConfirmationDialog
import com.lasso.lassoapp.screens.utils.LassoDialogFrame
import com.lasso.lassoapp.screens.utils.toEpochMillisToLocalDateTime
import com.lasso.lassoapp.screens.utils.toLocalDateTimeString
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

private enum class AppointmentPeriod(val label: String) {
    All("Todas"),
    ThisWeek("Esta semana"),
    ThisMonth("Este mes"),
    Custom("Personalizado"),
}

@Composable
internal fun ClientAppointmentHistoryDialog(
    client: Client,
    appointments: List<SavedAppointment>,
    api: LassoApi,
    onDismiss: () -> Unit,
    onUpdated: (SavedAppointment) -> Unit,
    onDeleted: (Int) -> Unit,
    onSalePaymentsUpdated: (SaleApiResponse) -> Unit,
) {
    var period by remember { mutableStateOf(AppointmentPeriod.All) }
    var showDatePicker by remember { mutableStateOf(false) }
    var customStart by remember { mutableStateOf<Long?>(null) }
    var customEnd by remember { mutableStateOf<Long?>(null) }
    var editing by remember { mutableStateOf<SavedAppointment?>(null) }
    var confirmingDelete by remember { mutableStateOf<SavedAppointment?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val busy = isSaving || isDeleting
    val scope = rememberCoroutineScope()
    val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    val range = when (period) {
        AppointmentPeriod.All -> null
        AppointmentPeriod.ThisWeek -> today.minus(today.dayOfWeek.ordinal, DateTimeUnit.DAY)..today
        AppointmentPeriod.ThisMonth -> LocalDate(today.year, today.month, 1)..today
        AppointmentPeriod.Custom -> {
            val start = customStart?.let(::pickerDate)
            val end = customEnd?.let(::pickerDate)
            if (start != null && end != null) start..end else null
        }
    }
    val visibleAppointments = remember(appointments, range) {
        if (range == null) appointments
        else appointments.filter { it.startsAt.toEpochMillisToLocalDateTime().date in range }
    }

    LassoDialogFrame(
        onDismiss = { if (!busy) onDismiss() },
        expanded = true,
        color = MaterialTheme.colorScheme.background,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, top = 12.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Historial de citas",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            IconButton(onClick = onDismiss, enabled = !busy) {
                Icon(Icons.Default.Close, contentDescription = "Cerrar historial de citas")
            }
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppointmentHistoryTotal(visibleAppointments.size)
            PeriodChipsRow(
                selected = period,
                onSelect = {
                    if (it == AppointmentPeriod.Custom) showDatePicker = true
                    else period = it
                },
                periods = AppointmentPeriod.entries,
                label = AppointmentPeriod::label,
            )
            if (editing == null) {
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(start = 20.dp, top = 8.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (visibleAppointments.isEmpty()) {
                item {
                    Text(
                        if (appointments.isEmpty()) "Este cliente todavía no tiene citas pasadas"
                        else "No hay citas en este periodo",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(visibleAppointments, key = SavedAppointment::id) { appointment ->
                ClientHistoryAppointmentCard(
                    appointment = appointment,
                    enabled = !busy,
                    onEdit = {
                        error = null
                        editing = appointment
                    },
                    onDelete = {
                        error = null
                        confirmingDelete = appointment
                    },
                )
            }
        }
    }

    if (showDatePicker) {
        CalendarDateRangeDialog(
            onDismiss = { showDatePicker = false },
            onConfirm = { start, end ->
                customStart = start
                customEnd = end
                period = AppointmentPeriod.Custom
                showDatePicker = false
            },
            initialStartMillis = customStart,
            initialEndMillis = customEnd,
        )
    }

    editing?.let { appointment ->
        ClientHistoryAppointmentEditor(
            api = api,
            client = client,
            appointment = appointment,
            isSaving = isSaving,
            isDeleting = isDeleting,
            error = error,
            onDismiss = {
                editing = null
                error = null
            },
            onDelete = { confirmingDelete = appointment },
            onHistoryAppointmentChanged = { id, updated ->
                if (editing?.id == id) {
                    editing = null
                    error = null
                }
                if (updated != null) onUpdated(updated) else onDeleted(id)
            },
            onSalePaymentsUpdated = onSalePaymentsUpdated,
            onSave = { request ->
                if (!busy) {
                    isSaving = true
                    error = null
                    scope.launch {
                        try {
                            val saved = api.editAppointment(appointment.id, request)
                            editing = null
                            onUpdated(saved)
                        } catch (exception: CancellationException) {
                            throw exception
                        } catch (exception: Exception) {
                            error = exception.message ?: "No se pudo guardar la cita"
                        } finally {
                            isSaving = false
                        }
                    }
                }
            },
        )
    }

    confirmingDelete?.let { appointment ->
        DestructiveConfirmationDialog(
            title = "Eliminar cita",
            message = "¿Quieres eliminar la cita del ${appointment.startsAt.toLocalDateTimeString()}?",
            confirmLabel = "Eliminar",
            onDismiss = { confirmingDelete = null },
            onConfirm = {
                confirmingDelete = null
                if (!busy) {
                    isDeleting = true
                    error = null
                    scope.launch {
                        try {
                            api.deleteAppointment(appointment.id)
                            editing = null
                            onDeleted(appointment.id)
                        } catch (exception: CancellationException) {
                            throw exception
                        } catch (exception: Exception) {
                            error = exception.message ?: "No se pudo eliminar la cita"
                        } finally {
                            isDeleting = false
                        }
                    }
                }
            },
        )
    }
}

private fun pickerDate(epochMillis: Long): LocalDate =
    Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(TimeZone.UTC).date

@Composable
private fun AppointmentHistoryTotal(total: Int) {
    val primary = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier.fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .background(Brush.linearGradient(listOf(primary.copy(alpha = .12f), primary.copy(alpha = .05f))), shape)
            .padding(16.dp),
    ) {
        Text("Total de citas", style = MaterialTheme.typography.bodySmall)
        Text(
            total.toString(),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = primary,
        )
    }
}
