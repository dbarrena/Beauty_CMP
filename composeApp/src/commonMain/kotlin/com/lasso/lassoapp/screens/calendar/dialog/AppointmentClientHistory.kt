package com.lasso.lassoapp.screens.calendar.dialog

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.lasso.lassoapp.model.SaleApiResponse
import com.lasso.lassoapp.model.SavedAppointment
import com.lasso.lassoapp.screens.clients.dialog.ClientHistoryCards
import com.lasso.lassoapp.ui.theme.LassoTextMuted

@Composable
internal fun AppointmentClientHistory(
    clientId: Int,
    enabled: Boolean,
    onAppointmentChanged: (Int, SavedAppointment?) -> Unit,
    onSalePaymentsUpdated: (SaleApiResponse) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "Client history chevron",
    )

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .heightIn(min = 48.dp)
                .semantics { stateDescription = if (expanded) "Expandido" else "Contraído" }
                .clickable(enabled = enabled, role = Role.Button) { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppointmentFieldLabel("Historial de cliente", modifier = Modifier.weight(1f))
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                modifier = Modifier.graphicsLayer { rotationZ = chevronRotation },
                tint = LassoTextMuted,
            )
        }

        if (expanded) {
            val cardsRequester = remember { BringIntoViewRequester() }
            var cardsPositioned by remember { mutableStateOf(false) }
            LaunchedEffect(cardsPositioned) {
                if (cardsPositioned) cardsRequester.bringIntoView()
            }

            Box(
                Modifier.bringIntoViewRequester(cardsRequester)
                    .onGloballyPositioned { cardsPositioned = true },
            ) {
                ClientHistoryCards(clientId, onAppointmentChanged, onSalePaymentsUpdated)
            }
        }
    }
}
