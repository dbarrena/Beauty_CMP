package com.lasso.lassoapp.screens.employees.dialog.edit

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lasso.lassoapp.ui.theme.LassoTertiary
import com.lasso.lassoapp.screens.utils.RequestFailure
import com.lasso.lassoapp.screens.utils.RequestFailureSnackbar

@Composable
fun DisableEmployeeConfirmationDialog(
    employeeName: String,
    isLoading: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = LassoTertiary) },
        title = { Text("Desactivar empleado") },
        text = {
            Column {
                Text("¿Estás seguro de que quieres desactivar a $employeeName? Ya no podrá iniciar sesión ni aparecerá en la lista de empleados activos. Su historial se conservará.")
                RequestFailureSnackbar(remember(error) { error?.let(::RequestFailure) })
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = LassoTertiary)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text("Desactivar")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isLoading) { Text("Cancelar") }
        }
    )
}
