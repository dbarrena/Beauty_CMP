package com.lasso.lassoapp.screens.employees.dialog.edit

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.lasso.lassoapp.model.Employee
import com.lasso.lassoapp.screens.employees.dialog.EmployeeConfigurationFields
import com.lasso.lassoapp.screens.employees.dialog.new.EmployeeField
import com.lasso.lassoapp.screens.utils.RequestFailure
import com.lasso.lassoapp.screens.utils.RequestFailureSnackbar
import com.lasso.lassoapp.ui.theme.LassoPrimary
import com.lasso.lassoapp.ui.theme.LassoSurfaceVariant
import com.lasso.lassoapp.ui.theme.LassoTextMuted
import com.lasso.lassoapp.ui.theme.LassoTextPrimary
import com.lasso.lassoapp.ui.theme.LassoTertiary

@Composable
fun EditEmployeeDialog(
    employee: Employee,
    isLoading: Boolean = false,
    onDismiss: () -> Unit,
    onDisable: () -> Unit,
    saveFailure: RequestFailure? = null,
    onEdit: (Employee) -> Unit
) {
    var name by remember { mutableStateOf(employee.name) }
    var email by remember { mutableStateOf(employee.email) }
    var role by remember { mutableStateOf(employee.role) }
    var productCommission by remember { mutableStateOf(employee.productCommissionPercentage ?: "0") }
    var serviceCommission by remember { mutableStateOf(employee.serviceCommissionPercentage ?: "0") }
    var showRoleMenu by remember { mutableStateOf(false) }
    var calendarColor by remember(employee.id) { mutableStateOf(employee.calendarColor) }
    var isDisplayedOnCalendar by remember(employee.id) { mutableStateOf(employee.isDisplayedOnCalendar) }
    var canSeeClients by remember(employee.id) { mutableStateOf(employee.canSeeClients) }
    var canSeeSales by remember(employee.id) { mutableStateOf(employee.canSeeSales) }
    var canViewFullCalendar by remember(employee.id) { mutableStateOf(employee.canViewFullCalendar) }
    var allowOverlappingAppointments by remember(employee.id) { mutableStateOf(employee.allowOverlappingAppointments) }

    Dialog(onDismissRequest = { if (!isLoading) onDismiss() }) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Editar Perfil",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = LassoTextPrimary
                        ),
                        modifier = Modifier.padding(bottom = 24.dp)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                    ) {
                        // Nombre Field
                        EmployeeField(
                            label = "Nombre",
                            value = name,
                            onValueChange = { name = it },
                            enabled = !isLoading
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Email Field
                        EmployeeField(
                            label = "Email",
                            value = email,
                            onValueChange = { email = it },
                            enabled = !isLoading
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Role Field
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Cargo",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    color = LassoTextPrimary,
                                    fontSize = 14.sp
                                )
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .background(LassoSurfaceVariant, RoundedCornerShape(14.dp))
                                    .clickable(enabled = !isLoading) { showRoleMenu = true }
                                    .padding(horizontal = 16.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = role.replaceFirstChar { it.uppercase() },
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 16.sp)
                                    )
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = LassoTextMuted
                                    )
                                }
                                DropdownMenu(
                                    expanded = showRoleMenu,
                                    onDismissRequest = { showRoleMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Administrador") },
                                        onClick = {
                                            role = "administrador"
                                            showRoleMenu = false
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Empleado") },
                                        onClick = {
                                            role = "empleado"
                                            showRoleMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Commissions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                EmployeeField(
                                    label = "Comisión Prod. (%)",
                                    value = productCommission,
                                    onValueChange = { productCommission = it },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    enabled = !isLoading
                                )
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                EmployeeField(
                                    label = "Comisión Serv. (%)",
                                    value = serviceCommission,
                                    onValueChange = { serviceCommission = it },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    enabled = !isLoading
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))
                        EmployeeConfigurationFields(
                            calendarColor = calendarColor,
                            onCalendarColorChange = { calendarColor = it },
                            isDisplayedOnCalendar = isDisplayedOnCalendar,
                            onDisplayedOnCalendarChange = { isDisplayedOnCalendar = it },
                            canSeeClients = canSeeClients,
                            canSeeSales = canSeeSales,
                            onCanSeeClientsChange = { canSeeClients = it },
                            onCanSeeSalesChange = { canSeeSales = it },
                            canViewFullCalendar = canViewFullCalendar,
                            onCanViewFullCalendarChange = { canViewFullCalendar = it },
                            allowOverlappingAppointments = allowOverlappingAppointments,
                            onAllowOverlappingAppointmentsChange = { allowOverlappingAppointments = it },
                            enabled = !isLoading,
                            isAdministrator = role.equals("administrador", ignoreCase = true),
                        )
                    }
                    Spacer(modifier = Modifier.height(32.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Save Button
                        Button(
                            onClick = {
                                onEdit(
                                    employee.copy(
                                        name = name,
                                        email = email,
                                        role = role,
                                        productCommissionPercentage = productCommission,
                                        serviceCommissionPercentage = serviceCommission,
                                        calendarColor = calendarColor,
                                        isDisplayedOnCalendar = isDisplayedOnCalendar,
                                        canSeeClients = canSeeClients,
                                        canSeeSales = canSeeSales,
                                        canViewFullCalendar = canViewFullCalendar,
                                        allowOverlappingAppointments = allowOverlappingAppointments
                                    )
                                )
                            },
                            enabled = name.isNotBlank() && email.isNotBlank() && !isLoading,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LassoPrimary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    text = "Guardar Cambios",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onDisable,
                            enabled = !isLoading,
                            modifier = Modifier.size(48.dp),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, LassoTertiary),
                            contentPadding = PaddingValues(0.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = LassoTertiary)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Desactivar empleado",
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Cancel Button
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = "Cancelar",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = LassoTextMuted,
                                fontSize = 16.sp
                            )
                        )
                    }
                }

                RequestFailureSnackbar(saveFailure, Modifier.align(Alignment.TopCenter))
                if (!isLoading) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 12.dp, y = (-12).dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = LassoTextMuted.copy(alpha = 0.7f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}
