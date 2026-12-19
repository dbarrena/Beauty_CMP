package com.lasso.lassoapp.screens.calendar

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.lasso.lassoapp.screens.pos.AppointmentPosDraft

import androidx.compose.runtime.Composable
import com.lasso.lassoapp.screens.calendar.dialog.AppointmentDialog
import com.lasso.lassoapp.screens.calendar.dialog.CalendarBlockDialog
import com.lasso.lassoapp.screens.clients.dialog.ClientDialog

/** Shared dialogs for both calendar shells. */
@Composable
internal fun CalendarDialogs(
    state: CalendarScreenState,
    viewModel: CalendarScreenViewModel,
    selectedEmployeeId: Int?,
    onOpenPos: ((AppointmentPosDraft) -> Unit)? = null
) {
    if (state.isDateDialogDisplayed) {
        CalendarDateDialog(
            selectedDate = state.selectedDate,
            viewMode = state.viewMode,
            onDismiss = viewModel::hideDateDialog,
            onDateSelected = viewModel::onDateSelected,
            onViewModeSelected = viewModel::onViewModeSelected,
        )
    }


    if (state.isCalendarBlockDialogDisplayed) {
        CalendarBlockDialog(
            initialDate = state.selectedDate,
            initialEmployeeId = selectedEmployeeId,
            employees = state.calendarBlockEmployees,
            isLoadingEmployees = state.isLoadingCalendarBlockEmployees,
            isSaving = state.isSavingCalendarBlock,
            error = state.calendarBlockError,
            onDismiss = viewModel::hideCalendarBlockDialog,
            onRetryEmployees = viewModel::loadCalendarBlockEmployees,
            onSave = { request ->
                if (state.selectedCalendarBlock == null) viewModel.createCalendarBlock(request)
                else viewModel.editCalendarBlock(request)
            },
            block = state.selectedCalendarBlock,
            isDeleting = state.isDeletingCalendarBlock,
            onDelete = viewModel::deleteCalendarBlock,
            employeeName = state.employeeSchedules.firstOrNull { it.id == state.selectedCalendarBlock?.employeeId }?.name,
        )
    }

    if (state.isAppointmentDialogDisplayed && state.selectedAppointment != null &&
        !viewModel.canEditCalendar(state.selectedAppointmentEmployeeId)
    ) {
        val appointment = state.selectedAppointment
        AlertDialog(
            onDismissRequest = viewModel::hideAppointmentDialog,
            title = { Text(appointment.client?.name ?: "Cita") },
            text = {
                Text(
                    listOfNotNull(
                        state.employeeSchedules.firstOrNull { it.id == state.selectedAppointmentEmployeeId }?.name,
                        appointment.services.joinToString(", ") { it.name },
                        state.events.firstOrNull { it.appointmentId == appointment.id }
                            ?.let { "${it.start} – ${it.end}" },
                        appointment.notes
                    ).joinToString("\n")
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::hideAppointmentDialog) {
                    Text("Cerrar")
                }
            }
        )
    } else if (state.isAppointmentDialogDisplayed) {
        AppointmentDialog(
            appointment = state.selectedAppointment,
            appointmentEmployeeId = state.selectedAppointmentEmployeeId,
            employees = state.employees,
            services = state.services,
            initialDate = state.initialAppointmentDate ?: state.selectedDate,
            initialStartMinutes = state.initialAppointmentStartMinutes,
            preferredClient = state.createdClient,
            isSaving = state.isSavingAppointment,
            isDeleting = state.isDeleting,
            optionsError = state.optionsError ?: state.mutationError,
            onDismiss = viewModel::hideAppointmentDialog,
            onEditClient = viewModel::showEditClientDialog,
            onResult = viewModel::saveAppointment,
            onSalePaymentsUpdated = viewModel::onSalePaymentsUpdated,
            onOpenPos = onOpenPos?.let { openPos ->
                { draft ->
                    viewModel.hideAppointmentDialog()
                    openPos(draft)
                }
            },
            onDelete = {
                state.selectedAppointment?.let { viewModel.deleteAppointment(it.id) }
            },
        )
    }

    if (state.isNewClientDialogDisplayed) {
        ClientDialog(
            client = state.editingClient,
            isLoading = state.isSavingClient,
            error = state.clientSaveError,
            onDismiss = viewModel::hideNewClientDialog,
            onSave = viewModel::saveClient,
            onAppointmentChanged = viewModel::onClientHistoryAppointmentChanged,
            onSalePaymentsUpdated = viewModel::onSalePaymentsUpdated,
        )
    }
}
