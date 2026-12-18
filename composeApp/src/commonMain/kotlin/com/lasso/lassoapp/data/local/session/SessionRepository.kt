package com.lasso.lassoapp.data.local.session

import com.lasso.lassoapp.data.local.dao.SessionDao
import com.lasso.lassoapp.model.Employee
import com.lasso.lassoapp.model.room.Session
import com.lasso.lassoapp.data.remote.LassoApiException
import com.lasso.lassoapp.data.remote.endpoints.EmployeesApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class SessionRepository(
    private val sessionDao: SessionDao
) {
    private val _sessionChanges = MutableStateFlow(0L)
    val sessionChanges = _sessionChanges.asStateFlow()

    private fun sessionChanged() { _sessionChanges.update { it + 1 } }

    suspend fun saveSession(employee: Employee, token: String) {
        val sessionEntity = Session(
            employeeId = employee.id,
            partnerId = employee.partnerId,
            partnerName = employee.partners?.name.orEmpty(),
            employeeName = employee.name,
            employeeRole = employee.role,
            token = token,
            canSeeClients = employee.canSeeClients,
            canSeeSales = employee.canSeeSales,
            canViewFullCalendar = employee.canViewFullCalendar,
            allowOverlappingAppointments = employee.allowOverlappingAppointments,
        )

        sessionDao.replaceSession(sessionEntity)
        sessionChanged()
    }

    suspend fun getBranches(): List<Session> = sessionDao.getSessions().drop(1)

    suspend fun addBranch(employee: Employee, token: String) {
        require(sessionDao.getSession()?.isAdmin == true) { "Solo los administradores pueden agregar sucursales." }
        require(token.isNotBlank()) { "No se recibió un token de sesión válido." }
        sessionDao.rememberBranch(Session(
            partnerId = employee.partnerId, employeeId = employee.id,
            partnerName = employee.partners?.name.orEmpty(), employeeName = employee.name,
            employeeRole = employee.role, token = token,
            canSeeClients = employee.canSeeClients,
            canSeeSales = employee.canSeeSales, canViewFullCalendar = employee.canViewFullCalendar,
            allowOverlappingAppointments = employee.allowOverlappingAppointments,
        ))
    }

    suspend fun switchBranch(partnerId: Int) {
        sessionDao.switchBranch(partnerId)
        sessionChanged()
    }

    suspend fun getSession(): Session? {
        val session = sessionDao.getSession()
        return session
    }

    suspend fun updateProfile(employee: Employee) {
        val session = sessionDao.getSession() ?: return
        if (session.employeeId != employee.id || session.partnerId != employee.partnerId) return
        updateProfileIfCurrent(session, employee)
    }

    private suspend fun updateProfileIfCurrent(session: Session, employee: Employee) {
        val updated = session.copy(
            employeeName = employee.name, employeeRole = employee.role,
            canSeeClients = employee.canSeeClients,
            canSeeSales = employee.canSeeSales, canViewFullCalendar = employee.canViewFullCalendar,
            allowOverlappingAppointments = employee.allowOverlappingAppointments,
        )
        if (updated != session && sessionDao.updateIfCurrent(session, updated)) sessionChanged()
    }

    // Runs after cached startup, never blocks showing the signed-in workspace.
    suspend fun refreshPermissions(api: EmployeesApi) {
        val session = sessionDao.getSession()?.takeIf { it.token.isNotBlank() } ?: return
        val employee = try {
            api.getProfile(session.employeeId)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            if (error is LassoApiException && error.statusCode == 401 && sessionDao.removeIfCurrent(session)) {
                sessionChanged()
            }
            return // Offline/server errors preserve the cached session.
        }
        if (employee.id != session.employeeId || employee.partnerId != session.partnerId) return
        updateProfileIfCurrent(session, employee)
    }

    suspend fun removeSession() {
        sessionDao.deleteAll()
        sessionChanged()
    }

    suspend fun getPartnerId(): Int? {
        return sessionDao.getSession()?.partnerId
    }

    suspend fun getEmployeeId(): Int? {
        return sessionDao.getSession()?.employeeId
    }

    suspend fun getToken(): String? = sessionDao.getSession()?.token

    suspend fun isLoggedIn(): Boolean {
        return !sessionDao.getSession()?.token.isNullOrBlank()
    }
}
