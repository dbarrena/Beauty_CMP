package com.lasso.lassoapp.desktop

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.lasso.lassoapp.screens.configuration.ConfigurationScreenContent
import com.lasso.lassoapp.screens.configuration.ConfigurationScreenRoutes
import com.lasso.lassoapp.screens.employees.dialog.EmployeeConfigurationFields
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals

class ClientPermissionsUiTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun employeeSwitchCanBeChangedAndAdministratorAlwaysHasAccess() {
        val enabled = mutableStateOf(false)
        val admin = mutableStateOf(false)
        compose.setContent {
            MaterialTheme {
                EmployeeConfigurationFields(
                    calendarColor = null, onCalendarColorChange = {},
                    isDisplayedOnCalendar = true, onDisplayedOnCalendarChange = {},
                    canSeeClients = enabled.value, onCanSeeClientsChange = { enabled.value = it },
                    canSeeSales = false, onCanSeeSalesChange = {},
                    canViewFullCalendar = false, onCanViewFullCalendarChange = {},
                    allowOverlappingAppointments = false, onAllowOverlappingAppointmentsChange = {},
                    isAdministrator = admin.value,
                )
            }
        }
        val permission = compose.onNodeWithText("Puede ver clientes y clientes inactivos")
        permission.assertIsOff().performClick().assertIsOn()
        permission.performClick().assertIsOff()
        compose.runOnIdle { admin.value = true }
        permission.assertIsOn().assertIsNotEnabled()
    }

    @Test
    fun permissionShowsBothClientSectionsWithoutGrantingAdminOptions() {
        val enabled = mutableStateOf(false)
        val admin = mutableStateOf(false)
        var selected: ConfigurationScreenRoutes? = null
        compose.setContent {
            MaterialTheme {
                ConfigurationScreenContent({}, { selected = it }, isAdmin = admin.value,
                    canViewClients = enabled.value)
            }
        }
        compose.onNodeWithText("Clientes").assertDoesNotExist()
        compose.onNodeWithText("Clientes inactivos").assertDoesNotExist()
        compose.runOnIdle { enabled.value = true }
        compose.onNodeWithText("Clientes").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(ConfigurationScreenRoutes.CLIENTS, selected) }
        compose.onNodeWithText("Clientes inactivos").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(ConfigurationScreenRoutes.INACTIVE_CLIENTS, selected) }
        compose.onNodeWithText("Empleados").assertDoesNotExist()
        compose.onNodeWithText("Comisiones").assertDoesNotExist()
        compose.runOnIdle { enabled.value = false }
        compose.onNodeWithText("Clientes").assertDoesNotExist()
        compose.onNodeWithText("Clientes inactivos").assertDoesNotExist()
        compose.runOnIdle { admin.value = true }
        compose.onNodeWithText("Clientes").assertExists()
        compose.onNodeWithText("Clientes inactivos").assertExists()
    }
}
