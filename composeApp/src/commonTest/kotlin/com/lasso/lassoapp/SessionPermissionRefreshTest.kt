package com.lasso.lassoapp

import androidx.lifecycle.ViewModelStore
import com.lasso.lassoapp.data.local.dao.SessionDao
import com.lasso.lassoapp.data.local.session.SessionRepository
import com.lasso.lassoapp.data.remote.LassoApiException
import com.lasso.lassoapp.data.remote.endpoints.EmployeesApi
import com.lasso.lassoapp.data.remote.endpoints.ProfileUpdateRequest
import com.lasso.lassoapp.model.Employee
import com.lasso.lassoapp.model.EmployeeRegistrationRequest
import com.lasso.lassoapp.model.room.Session
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class SessionPermissionRefreshTest {
    private class MemoryDao : SessionDao {
        private val rows = mutableMapOf<Int, Session>()
        private var nextId = 1
        var writes = 0
        override suspend fun insert(session: Session): Long {
            writes++
            val id = session.id.takeIf { it != 0 } ?: nextId++
            rows[id] = session.copy(id = id)
            return id.toLong()
        }
        override suspend fun getSession() = getSessions().firstOrNull()
        override suspend fun getSessions() = rows.values.sortedBy { it.id }
        override suspend fun deleteAll() = rows.size.also { rows.clear() }
    }

    private class Api(val profile: suspend (Int) -> Employee) : EmployeesApi {
        override suspend fun getProfile(id: Int) = profile(id)
        override suspend fun updateProfile(id: Int, request: ProfileUpdateRequest): Employee = error("Unexpected")
        override suspend fun registerEmployee(employee: EmployeeRegistrationRequest): Employee = error("Unexpected")
        override suspend fun getEmployees(): List<Employee> = error("Unexpected")
        override suspend fun editEmployee(employee: Employee): Employee = error("Unexpected")
        override suspend fun disableEmployee(id: Int): String? = error("Unexpected")
    }

    private val admin = Employee(8, "Ana", "ana@example.test", role = "administrador", partnerId = 7, updatedAt = null)
    private val employee = admin.copy(role = "empleado", canSeeClients = true, canSeeSales = true,
        canViewFullCalendar = true, allowOverlappingAppointments = true)

    @Test
    fun startupShowsCachedRoleThenPublishesRefreshedPermissionsWithoutLoggingOut() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val repository = SessionRepository(MemoryDao())
            repository.saveSession(admin, "token")
            val response = CompletableDeferred<Employee>()
            val model = AppViewModel(repository, Api { id -> assertEquals(8, id); response.await() })
            store.put("app", model)
            runCurrent()
            assertTrue(model.state.value.isAdmin)
            assertEquals(true, model.state.value.isLoggedIn)
            val oldKey = model.state.value.session?.accessKey
            response.complete(employee)
            runCurrent()
            assertFalse(model.state.value.isAdmin)
            assertEquals(true, model.state.value.isLoggedIn)
            assertNotEquals(oldKey, model.state.value.session?.accessKey)
            assertEquals("token", repository.getToken())
            assertTrue(repository.getSession()!!.canViewClients)
            assertTrue(repository.getSession()!!.canSeeSales)
            assertTrue(repository.getSession()!!.canViewFullCalendar)
            assertTrue(repository.getSession()!!.canManageFullCalendar)
            assertTrue(repository.getSession()!!.allowOverlappingAppointments)
        } finally {
            store.clear()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun unchangedPermissionsDoNotWriteOrRebuildAndFlagOnlyChangesArePublished() = runTest {
        val dao = MemoryDao()
        val repository = SessionRepository(dao)
        repository.saveSession(employee, "token")
        val revision = repository.sessionChanges.value
        val writes = dao.writes
        repository.refreshPermissions(Api { employee })
        assertEquals(writes, dao.writes)
        assertEquals(revision, repository.sessionChanges.value)
        val oldKey = repository.getSession()!!.accessKey
        repository.refreshPermissions(Api { employee.copy(canViewFullCalendar = false, canSeeClients = false, canSeeSales = false,
            allowOverlappingAppointments = false) })
        assertNotEquals(oldKey, repository.getSession()!!.accessKey)
        assertFalse(repository.getSession()!!.canViewFullCalendar)
        assertFalse(repository.getSession()!!.canManageFullCalendar)
        assertFalse(repository.getSession()!!.canViewClients)
        assertFalse(repository.getSession()!!.canSeeSales)
        assertFalse(repository.getSession()!!.allowOverlappingAppointments)
    }

    @Test
    fun offlineAndServerErrorsPreserveSessionButRevokedTokensReturnToLogin() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val store = ViewModelStore()
        try {
            val repository = SessionRepository(MemoryDao())
            repository.saveSession(employee, "token")
            val original = repository.getSession()
            for (error in listOf(IllegalStateException("Offline"), LassoApiException("Unavailable", 500))) {
                repository.refreshPermissions(Api { throw error })
                assertEquals(original, repository.getSession())
            }
            val model = AppViewModel(repository, Api { throw LassoApiException("Revoked", 401) })
            store.put("app", model)
            runCurrent()
            assertEquals(false, model.state.value.isLoggedIn)
            assertNull(repository.getSession())
        } finally {
            store.clear()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun oldResponsesCannotOverwriteLogoutLoginOrBranchSwitch() = runTest {
        for (action in listOf("logout", "login", "branch")) {
            for (revoked in listOf(false, true)) {
                val repository = SessionRepository(MemoryDao())
                repository.saveSession(admin, "old-token")
                val response = CompletableDeferred<Employee>()
                val refresh = launch { repository.refreshPermissions(Api { response.await() }) }
                runCurrent()
                when (action) {
                    "logout" -> repository.removeSession()
                    "login" -> repository.saveSession(admin, "new-token")
                    else -> {
                        repository.addBranch(admin.copy(id = 9, partnerId = 9), "branch-token")
                        repository.switchBranch(9)
                    }
                }
                val current = repository.getSession()
                if (revoked) response.completeExceptionally(LassoApiException("Revoked", 401))
                else response.complete(employee)
                refresh.join()
                assertEquals(current, repository.getSession())
            }
        }
    }

    @Test
    fun refreshSkipsSignedOutSessionsAndRejectsAnotherAccountProfile() = runTest {
        val repository = SessionRepository(MemoryDao())
        repository.refreshPermissions(Api { error("Must not fetch a signed-out profile") })
        repository.saveSession(admin, "token")
        val original = repository.getSession()
        repository.refreshPermissions(Api { employee.copy(partnerId = 99) })
        assertEquals(original, repository.getSession())
        repository.refreshPermissions(Api { employee.copy(id = 99) })
        assertEquals(original, repository.getSession())
    }
}
