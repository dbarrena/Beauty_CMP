package com.lasso.lassoapp.screens.clients.dialog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.lasso.lassoapp.data.local.session.SessionRepository
import com.lasso.lassoapp.data.remote.LassoApi
import com.lasso.lassoapp.model.AppointmentClientSummary
import com.lasso.lassoapp.model.AppointmentWriteRequest
import com.lasso.lassoapp.model.CalendarAppointment
import com.lasso.lassoapp.model.Client
import com.lasso.lassoapp.model.Employee
import com.lasso.lassoapp.model.SaleApiResponse
import com.lasso.lassoapp.model.SavedAppointment
import com.lasso.lassoapp.model.Service
import com.lasso.lassoapp.screens.calendar.dialog.AppointmentDialog
import com.lasso.lassoapp.screens.utils.toEpochMillisToLocalDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.koin.compose.koinInject

@Composable
internal fun ClientHistoryAppointmentEditor(
    api: LassoApi,
    client: Client,
    appointment: SavedAppointment,
    isSaving: Boolean,
    isDeleting: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onSave: (AppointmentWriteRequest) -> Unit,
    onHistoryAppointmentChanged: (Int, SavedAppointment?) -> Unit,
    onSalePaymentsUpdated: (SaleApiResponse) -> Unit,
) {
    val sessions = koinInject<SessionRepository>()
    var employees by remember(appointment.id) { mutableStateOf(emptyList<Employee>()) }
    var services by remember(appointment.id) { mutableStateOf(emptyList<Service>()) }
    var optionsError by remember(appointment.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(appointment.id, api, sessions) {
        try {
            val session = sessions.getSession() ?: error("No se encontró una sesión activa")
            val (editableEmployees, availableServices) = coroutineScope {
                val employeesRequest = async { api.getEmployees() }
                val servicesRequest = async { api.getServices() }
                employeesRequest.await().filter { session.canManageFullCalendar || it.id == session.employeeId } to
                    servicesRequest.await()
            }
            employees = editableEmployees.sortedBy(Employee::name)
            services = availableServices.sortedBy(Service::name)
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            optionsError = exception.message ?: "No se pudieron cargar los datos de la cita"
        }
    }

    AppointmentDialog(
        appointment = CalendarAppointment(
            id = appointment.id,
            client = AppointmentClientSummary(client.id, client.name),
            services = appointment.services,
            startsAt = appointment.startsAt,
            endsAt = appointment.endsAt,
            notes = appointment.notes,
        ),
        appointmentEmployeeId = appointment.employeeId,
        employees = employees,
        services = services,
        initialDate = appointment.startsAt.toEpochMillisToLocalDateTime().date,
        preferredClient = client,
        isSaving = isSaving,
        isDeleting = isDeleting,
        optionsError = error ?: optionsError,
        onDismiss = onDismiss,
        onEditClient = null,
        onResult = onSave,
        onDelete = onDelete,
        onHistoryAppointmentChanged = onHistoryAppointmentChanged,
        onSalePaymentsUpdated = onSalePaymentsUpdated,
    )
}
