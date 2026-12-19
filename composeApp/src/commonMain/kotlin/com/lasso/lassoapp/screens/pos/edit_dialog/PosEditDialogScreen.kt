package com.lasso.lassoapp.screens.pos.edit_dialog

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lasso.lassoapp.screens.pos.SelectedPosItem
import com.lasso.lassoapp.screens.utils.DialogContentScaffold
import com.lasso.lassoapp.screens.utils.LassoDialogFrame

@Composable
fun PosEditDialogScreen(
    item: SelectedPosItem,
    onDismiss: () -> Unit,
    onSave: (SelectedPosItem) -> Unit
) {
    var quantity by remember(item) { mutableStateOf(TextFieldValue(item.quantity.toString())) }
    var price by remember(item) { mutableStateOf(TextFieldValue(item.price.toString())) }
    val parsedQuantity = quantity.text.toIntOrNull()
    val parsedPrice = price.text.toDoubleOrNull()
    val quantityValid = parsedQuantity != null && parsedQuantity > 0
    val priceValid = parsedPrice != null && parsedPrice.isFinite() && parsedPrice >= 0

    LassoDialogFrame(onDismiss = onDismiss, shape = RoundedCornerShape(16.dp)) {
        DialogContentScaffold(
            onClose = onDismiss,
            header = {
                Text(
                    "Editar selección",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
            },
            actions = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (quantityValid && priceValid) {
                                onSave(item.copy(quantity = parsedQuantity, price = parsedPrice))
                            }
                        },
                        enabled = quantityValid && priceValid,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        Text("Confirmar cambios", fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    ) {
                        Text("Cancelar", fontWeight = FontWeight.SemiBold)
                    }
                }
            },
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    item.lassoItem.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                PosEditField(
                    label = "Cantidad",
                    keyboardType = KeyboardType.Number,
                    value = quantity,
                    onValueChange = { quantity = it },
                    isError = !quantityValid,
                )
                PosEditField(
                    label = "Precio",
                    keyboardType = KeyboardType.Decimal,
                    value = price,
                    onValueChange = { price = it },
                    isError = !priceValid,
                )
            }
        }
    }
}

@Composable
private fun PosEditField(
    label: String,
    keyboardType: KeyboardType,
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    isError: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    var selectOnFocus by remember { mutableStateOf(false) }
    var pointerDown by remember { mutableStateOf(false) }
    LaunchedEffect(selectOnFocus, pointerDown) {
        if (selectOnFocus && !pointerDown) {
            onValueChange(value.copy(selection = TextRange(0, value.text.length)))
            selectOnFocus = false
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.clearAndSetSemantics {},
        )
        TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth()
                .onFocusChanged { selectOnFocus = it.isFocused }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        pointerDown = true
                        try {
                            // Let the text field place its cursor before selecting the full value.
                            do {
                                val event = awaitPointerEvent(PointerEventPass.Final)
                            } while (event.changes.any { it.pressed })
                        } finally {
                            pointerDown = false
                        }
                    }
                }
                .semantics { contentDescription = label },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            isError = isError,
            shape = RoundedCornerShape(20.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = colors.surfaceVariant,
                unfocusedContainerColor = colors.surfaceVariant,
                errorContainerColor = colors.surfaceVariant,
                unfocusedIndicatorColor = Color.Transparent,
            ),
        )
    }
}
