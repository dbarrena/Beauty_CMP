package com.lasso.lassoapp.screens.calendar.dialog

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lasso.lassoapp.model.AppointmentServiceSummary
import com.lasso.lassoapp.ui.theme.LassoPrimary
import com.lasso.lassoapp.ui.theme.LassoSurfaceVariant
import com.lasso.lassoapp.ui.theme.LassoTextMuted

@Composable
internal fun AppointmentServiceField(
    selectedServices: List<AppointmentServiceSummary>,
    enabled: Boolean,
    onSearchClick: () -> Unit,
    onServiceRemoved: (Int) -> Unit,
    label: String = "Servicios (opcional)",
    searchPlaceholder: String? = null,
    showSearch: Boolean = true,
) {
    AppointmentFieldLabel(label)

    selectedServices.forEachIndexed { index, selectedService ->
        Surface(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            shape = RoundedCornerShape(24.dp),
            color = LassoPrimary,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = selectedService.name,
                    color = Color.White,
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { onServiceRemoved(selectedService.id) }, enabled = enabled) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Quitar ${selectedService.name}",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        if (showSearch || index < selectedServices.lastIndex) {
            Spacer(Modifier.height(8.dp))
        }
    }

    if (!showSearch) return

    Surface(
        onClick = onSearchClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        shape = RoundedCornerShape(24.dp),
        color = LassoSurfaceVariant,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Default.Search,
                contentDescription = null,
                tint = LassoTextMuted,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = searchPlaceholder ?: if (selectedServices.isEmpty()) "Buscar servicio..." else "Agregar otro servicio...",
                color = LassoTextMuted,
                fontSize = 14.sp,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}
