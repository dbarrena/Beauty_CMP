package com.lasso.lassoapp.screens.clients.inactive

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.lasso.lassoapp.ui.theme.LassoPrimary
import com.lasso.lassoapp.ui.theme.LassoSurfaceVariant
import com.lasso.lassoapp.ui.theme.LassoTextPrimary
import com.lasso.lassoapp.screens.calendar.dialog.AppointmentFieldLabel
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CustomInactivityPeriodDialog(
    initial: InactivityPeriod,
    serviceSelected: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (InactivityPeriod) -> Unit,
) {
    var quantity by rememberSaveable { mutableStateOf(initial.amount.toString()) }
    var unitName by rememberSaveable { mutableStateOf(initial.unit.name) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    val unit = InactivityUnit.valueOf(unitName)
    val period = quantity.toIntOrNull()?.takeIf { it > 0 }?.let { InactivityPeriod(it, unit) }
    val valid = period != null && inactivityRange(period, Clock.System.now(), TimeZone.currentSystemDefault()) != null
    val fieldColors = TextFieldDefaults.colors(
        focusedContainerColor = LassoSurfaceVariant,
        unfocusedContainerColor = LassoSurfaceVariant,
        errorContainerColor = LassoSurfaceVariant,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        errorIndicatorColor = Color.Transparent,
        cursorColor = LassoPrimary,
        focusedTextColor = LassoTextPrimary,
        unfocusedTextColor = LassoTextPrimary,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Período personalizado", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Text("Buscar clientes sin actividad durante:")
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        AppointmentFieldLabel("Cantidad")
                        TextField(
                            value = quantity,
                            onValueChange = { quantity = it },
                            singleLine = true,
                            isError = !valid,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(20.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Column(Modifier.weight(1.3f)) {
                        AppointmentFieldLabel("Unidad")
                        ExposedDropdownMenuBox(
                            expanded = expanded,
                            onExpandedChange = { expanded = it },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            TextField(
                                value = unit.label,
                                onValueChange = {},
                                readOnly = true,
                                singleLine = true,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                                shape = RoundedCornerShape(20.dp),
                                colors = fieldColors,
                                modifier = Modifier.menuAnchor().fillMaxWidth(),
                            )
                            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                InactivityUnit.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option.label) },
                                        onClick = { unitName = option.name; expanded = false },
                                    )
                                }
                            }
                        }
                    }
                }
                if (valid && period != null) {
                    Surface(color = LassoPrimary.copy(alpha = 0.12f), shape = RoundedCornerShape(12.dp)) {
                        Text(
                            text = if (serviceSelected) {
                                "Sin citas ni compras de este servicio durante ${period.description}."
                            } else {
                                "Sin citas ni compras durante ${period.description}."
                            },
                            modifier = Modifier.padding(16.dp),
                            color = LassoTextPrimary,
                        )
                    }
                } else {
                    Text(if (period == null) "Ingresa una cantidad entera mayor a cero." else "El período es demasiado largo. Elige una cantidad menor.",
                        color = MaterialTheme.colorScheme.error)
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
        confirmButton = {
            Button(
                onClick = { if (valid && period != null) onConfirm(period) },
                enabled = valid,
                shape = RoundedCornerShape(12.dp),
            ) { Text("Aplicar") }
        },
    )
}
