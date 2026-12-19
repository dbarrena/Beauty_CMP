package com.lasso.lassoapp.desktop

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runDesktopComposeUiTest
import com.lasso.lassoapp.model.Employee
import com.lasso.lassoapp.screens.employees.dialog.edit.EditEmployeeDialog
import com.lasso.lassoapp.screens.employees.dialog.new.NewEmployeeDialog
import org.junit.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class EmployeeDialogPermissionsTest {
    @Test
    fun administratorPermissionsAreOnAndLockedAndFollowRoleChanges() = runDesktopComposeUiTest(width = 1024, height = 1000) {
        setContent {
            MaterialTheme {
                EditEmployeeDialog(
                    employee = Employee(2, "Ana", "ana@example.test", role = "administrador", partnerId = 7, updatedAt = null),
                    onDismiss = {},
                    onDisable = {},
                    onEdit = {},
                )
            }
        }

        val clients = onNodeWithText("Puede ver clientes y clientes inactivos")
        val sales = onNodeWithText("Puede ver ventas del día")
        val calendar = onNodeWithText("Puede ver y modificar el calendario completo")
        clients.assertIsOn().assertIsNotEnabled()
        sales.assertIsOn().assertIsNotEnabled()
        calendar.assertIsOn().assertIsNotEnabled()
        onNodeWithText("Permitir citas empalmadas").assertIsEnabled()

        onNodeWithText("Administrador").performClick()
        onNodeWithText("Empleado").performClick()
        clients.assertIsOff().assertIsEnabled()
        sales.assertIsOff().assertIsEnabled()
        calendar.assertIsOff().assertIsEnabled()
    }

    @Test
    fun editEmployeeLoadsAndSavesClientPermission() = runDesktopComposeUiTest(width = 1024, height = 1000) {
        val employee = Employee(
            id = 2,
            name = "Ana",
            email = "ana@example.test",
            role = "empleado",
            partnerId = 7,
            updatedAt = null,
            canSeeClients = true,
        )
        val savedPermissions = mutableListOf<Boolean>()
        setContent {
            MaterialTheme {
                EditEmployeeDialog(
                    employee = employee,
                    onDismiss = {},
                    onDisable = {},
                    onEdit = { savedPermissions += it.canSeeClients },
                )
            }
        }

        val clients = onNodeWithText("Puede ver clientes y clientes inactivos")
        val save = onNodeWithText("Guardar Cambios")
        clients.assertIsOn().assertIsEnabled().performClick()
        clients.assertIsOff()
        save.performClick()
        clients.performClick()
        clients.assertIsOn()
        save.performClick()

        runOnIdle { assertEquals(listOf(false, true), savedPermissions) }
    }

    @Test
    fun newEmployeePermissionsTurnOnAndLockWhenAdministratorIsSelected() = runDesktopComposeUiTest(width = 1024, height = 1000) {
        setContent {
            MaterialTheme {
                NewEmployeeDialog(onDismiss = {}, onRegister = {})
            }
        }

        val sales = onNodeWithText("Puede ver ventas del día")
        val calendar = onNodeWithText("Puede ver y modificar el calendario completo")
        sales.assertIsOff().assertIsEnabled()
        calendar.assertIsOff().assertIsEnabled()

        onNodeWithText("Empleado").performClick()
        onNodeWithText("Administrador").performClick()
        sales.assertIsOn().assertIsNotEnabled()
        calendar.assertIsOn().assertIsNotEnabled()

        onNodeWithText("Administrador").performClick()
        onNodeWithText("Empleado").performClick()
        sales.assertIsOff().assertIsEnabled()
        calendar.assertIsOff().assertIsEnabled()
    }
}
