package com.lasso.lassoapp.screens.calendar.dialog

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lasso.lassoapp.model.AppointmentWriteRequest
import com.lasso.lassoapp.model.CalendarAppointment
import com.lasso.lassoapp.model.Client
import com.lasso.lassoapp.model.Employee
import com.lasso.lassoapp.model.Service
import com.lasso.lassoapp.model.SaleApiResponse
import com.lasso.lassoapp.screens.pos.v2.checkout_dialog.SalePaymentsDialog
import com.lasso.lassoapp.screens.pos.AppointmentPosDraft
import com.lasso.lassoapp.screens.calendar.CalendarPickerDialog
import com.lasso.lassoapp.screens.clients.ClientSelectorField
import com.lasso.lassoapp.screens.product_catalog.dialog.search_service.SearchServiceDialog
import com.lasso.lassoapp.screens.utils.DialogContentScaffold
import com.lasso.lassoapp.screens.utils.LassoDialogFrame
import com.lasso.lassoapp.screens.utils.formatDdMmYyyy
import com.lasso.lassoapp.ui.theme.LassoTextMuted
import com.lasso.lassoapp.ui.theme.LassoTextPrimary
import kotlinx.datetime.LocalDate

@Composable
fun AppointmentDialog(
    appointment: CalendarAppointment?,
    appointmentEmployeeId: Int?,
    employees: List<Employee>,
    services: List<Service>,
    initialDate: LocalDate,
    initialStartMinutes: Int? = null,
    preferredClient: Client? = null,
    isSaving: Boolean,
    isDeleting: Boolean,
    optionsError: String? = null,
    onDismiss: () -> Unit,
    onEditClient: (Client) -> Unit,
    onResult: (AppointmentWriteRequest) -> Unit,
    onDelete: () -> Unit,
    onOpenPos: ((AppointmentPosDraft) -> Unit)? = null,
    canViewPendingSales: Boolean = false,
    onSalePaymentsUpdated: (SaleApiResponse) -> Unit = {},
) {
    val formState =
        rememberAppointmentFormState(
            appointment = appointment,
            appointmentEmployeeId = appointmentEmployeeId,
            employees = employees,
            initialDate = initialDate,
            initialStartMinutes = initialStartMinutes,
            preferredClient = preferredClient,
        )
    val formScrollState = rememberScrollState()
    val isBusy = isSaving || isDeleting
    var showDatePicker by remember { mutableStateOf(false) }
    var showServiceSearch by remember { mutableStateOf(false) }
    var pendingSale by remember(appointment?.id, canViewPendingSales) { mutableStateOf<SaleApiResponse?>(null) }
    val posServices = formState.selectedServices.mapNotNull { selected ->
        services.firstOrNull { it.id == selected.id }
    }
    val canOpenPos = (formState.selectedClientId == null || formState.selectedClient != null) &&
        posServices.size == formState.selectedServices.size

    LaunchedEffect(optionsError) {
        if (optionsError != null) formScrollState.animateScrollTo(formScrollState.maxValue)
    }

    LassoDialogFrame(
        onDismiss = { if (!isBusy) onDismiss() },
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        expanded = true,
    ) {
        DialogContentScaffold(
            onClose = onDismiss,
            closeEnabled = !isBusy,
            scroll = formScrollState,
            modifier = Modifier.fillMaxSize(),
            header = { AppointmentDialogTitle(isEditing = appointment != null) },
            actions = {
                Column {
                    AppointmentDialogActions(
                        isEditing = appointment != null,
                        isValid = formState.isValid,
                        isSaving = isSaving,
                        isDeleting = isDeleting,
                        onSave = { onResult(formState.toRequest()) },
                        onDelete = onDelete,
                        canOpenPos = canOpenPos,
                        onOpenPos = onOpenPos?.let { openPos ->
                            { openPos(AppointmentPosDraft(formState.selectedClient, posServices)) }
                        },
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text(
                            "Cancelar",
                            color = LassoTextMuted,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp,
                        )
                    }
                }
            },
        ) {
            ClientSelectorField(
                selectedClient = formState.selectedClient,
                selectedClientId = formState.selectedClientId,
                selectedClientName = formState.selectedClient?.name ?: appointment?.client?.name,
                enabled = !isBusy,
                onClientSelected = formState::selectClient,
                onClientCreated = formState::selectClient,
                onClientRemoved = formState::clearClient,
                onEditClient = onEditClient,
                showWhatsAppAction = appointment != null,
                whatsAppMessage = formState.selectedClient?.let { client ->
                    buildString {
                        append("Hola ${client.name} te recordamos tu cita")
                        if (formState.selectedServices.isNotEmpty()) {
                            append(" para el servicio de ")
                            append(formState.selectedServices.joinToString(", ") { it.name })
                        }
                        append(" el día ${formState.selectedDate.formatDdMmYyyy()}")
                        append(" a las ${formatAppointmentTime(formState.startMinutes)}")
                    }
                },
            )

            AppointmentFormSpacer()
            AppointmentFieldLabel("Empleado")
            AppointmentPickerField(
                value = formState.selectedEmployee?.name,
                placeholder = "Empleado",
                options = employees,
                optionLabel = Employee::name,
                enabled = !isBusy,
                onSelected = formState::selectEmployee,
            )

            AppointmentFormSpacer()
            AppointmentServiceField(
                selectedServices = formState.selectedServices,
                enabled = !isBusy,
                onSearchClick = { showServiceSearch = true },
                onServiceRemoved = formState::removeService,
            )

            AppointmentFormSpacer()
            AppointmentDateField(
                date = formState.selectedDate,
                enabled = !isBusy,
                onClick = { showDatePicker = true },
            )

            AppointmentFormSpacer()
            AppointmentTimeRangeField(
                startMinutes = formState.startMinutes,
                endMinutes = formState.endMinutes,
                enabled = !isBusy,
                onStartSelected = formState::selectStartMinutes,
                onEndSelected = formState::selectEndMinutes,
            )

            AppointmentFormSpacer()
            AppointmentNotesField(
                notes = formState.notes,
                enabled = !isBusy,
                onNotesChanged = formState::updateNotes,
            )

            if (canViewPendingSales && appointment != null && formState.selectedClientId != null &&
                formState.selectedClientId == appointment.client?.id && appointment.pendingSales.isNotEmpty()
            ) {
                AppointmentFormSpacer()
                AppointmentPendingSales(
                    sales = appointment.pendingSales,
                    enabled = !isBusy,
                    onSaleClick = { pendingSale = it },
                )
            }

            optionsError?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
            }
        }
    }

    if (showDatePicker) {
        CalendarPickerDialog(
            initialDate = formState.selectedDate,
            onDismiss = { showDatePicker = false },
            onConfirm = {
                formState.selectDate(it)
                showDatePicker = false
            },
        )
    }

    pendingSale?.let { sale ->
        SalePaymentsDialog(
            saleId = sale.id,
            onSaleUpdated = onSalePaymentsUpdated,
            onDismiss = { pendingSale = null },
        )
    }

    if (showServiceSearch) {
        SearchServiceDialog(
            services = services.filter { service ->
                service.id != null && service.id > 0 &&
                    formState.selectedServices.none { it.id == service.id }
            },
            onDismiss = { showServiceSearch = false },
            onServiceSelected = formState::selectService,
        )
    }
}

@Composable
private fun AppointmentDialogTitle(isEditing: Boolean) {
    Text(
        text = if (isEditing) "Editar cita" else "Nueva cita",
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        style =
            MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                color = LassoTextPrimary,
            ),
        modifier = Modifier.fillMaxWidth(),
    )
}
