package com.lasso.lassoapp.desktop

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.*
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.lasso.lassoapp.data.remote.LassoApiException
import com.lasso.lassoapp.data.remote.endpoints.EmployeesApi
import com.lasso.lassoapp.data.remote.endpoints.ProfileUpdateRequest
import com.lasso.lassoapp.model.Employee
import com.lasso.lassoapp.model.EmployeeRegistrationRequest
import com.lasso.lassoapp.screens.employees.EmployeesScreen
import com.lasso.lassoapp.screens.employees.EmployeesViewModel
import org.junit.Test
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class EmployeeRequestFailureTest {
    @Test
    fun failedRegistrationKeepsTheEnteredNameAndEmailForRetry() = checkRetry(isEditing = false)

    @Test
    fun failedEditKeepsTheEnteredNameAndEmailForRetry() = checkRetry(isEditing = true)

    private fun checkRetry(isEditing: Boolean) = runDesktopComposeUiTest(width = 1024, height = 1000) {
        val api = FailingOnceEmployeesApi()
        val owner = object : ViewModelStoreOwner { override val viewModelStore = ViewModelStore() }
        val app = koinApplication { modules(module { factory { EmployeesViewModel(api) } }) }
        try {
            setContent {
                KoinIsolatedContext(app) {
                    CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                        MaterialTheme { EmployeesScreen() }
                    }
                }
            }
            if (isEditing) onNodeWithContentDescription("Editar").performClick()
            else onNodeWithText("Nuevo").performClick()

            val fields = onAllNodes(hasSetTextAction())
            fields[0].performTextReplacement("Ana López")
            fields[1].performTextReplacement("ana.lopez@example.test")
            val submit = onNodeWithText(if (isEditing) "Guardar Cambios" else "Registrar")
            if (!isEditing) submit.performScrollTo()
            submit.performClick()

            onNodeWithText("El correo ya está registrado.").assertIsDisplayed()
            fields[0].assertTextEquals("Ana López")
            fields[1].assertTextEquals("ana.lopez@example.test")
            submit.assertIsEnabled().performClick()

            runOnIdle {
                assertEquals(List(2) { "Ana López" to "ana.lopez@example.test" }, api.attempts)
            }
            submit.assertDoesNotExist()
        } finally {
            owner.viewModelStore.clear()
            app.close()
        }
    }

    private class FailingOnceEmployeesApi : EmployeesApi {
        private val employee = Employee(2, "Ana", "ana@example.test", role = "empleado", partnerId = 7, updatedAt = null)
        val attempts = mutableListOf<Pair<String, String>>()

        override suspend fun getEmployees() = listOf(employee)
        override suspend fun registerEmployee(employee: EmployeeRegistrationRequest) = save(employee.name, employee.email)
        override suspend fun editEmployee(employee: Employee) = save(employee.name, employee.email)
        override suspend fun getProfile(id: Int) = error("Unexpected profile load")
        override suspend fun updateProfile(id: Int, request: ProfileUpdateRequest) = error("Unexpected profile update")
        override suspend fun disableEmployee(id: Int) = error("Unexpected disable")

        private fun save(name: String, email: String): Employee {
            attempts += name to email
            if (attempts.size == 1) throw LassoApiException("El correo ya está registrado.", 409)
            return employee.copy(name = name, email = email)
        }
    }
}
