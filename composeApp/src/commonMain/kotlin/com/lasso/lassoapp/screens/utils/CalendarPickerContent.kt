package com.lasso.lassoapp.screens.utils

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lasso.lassoapp.ui.theme.LassoGray
import com.lasso.lassoapp.ui.theme.LassoOnPrimary
import com.lasso.lassoapp.ui.theme.LassoPrimary
import com.lasso.lassoapp.ui.theme.LassoSecondaryDark
import com.lasso.lassoapp.ui.theme.LassoSecondaryLight
import com.lasso.lassoapp.ui.theme.LassoTextPrimary
import com.lasso.lassoapp.utils.formatFullDateSpanish
import com.lasso.lassoapp.utils.formatMonthYearSpanish
import kotlinx.datetime.LocalDate

@Composable
internal fun CalendarPickerMonthTitle(
    month: LocalDate,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Start,
) {
    Text(
        text = month.formatMonthYearSpanish().replace(" de ", " ").replaceFirstChar { it.titlecase() },
        modifier = modifier.semantics { heading() },
        textAlign = textAlign,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = LassoTextPrimary,
        fontSize = 16.sp,
    )
}

@Composable
internal fun CalendarPickerWeekdays() {
    Row(Modifier.fillMaxWidth()) {
        listOf("Dom", "Lun", "Mar", "Mié", "Jue", "Vie", "Sáb").forEach { day ->
            Text(
                text = day,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall,
                color = LassoGray,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
internal fun CalendarPickerDay(
    date: LocalDate,
    isToday: Boolean,
    isSelected: Boolean,
    isInRange: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectionLabel: String? = null,
) {
    val showTodayHighlight = isToday && !isSelected
    val shape = if (showTodayHighlight) CircleShape else RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .fillMaxHeight()
            .semantics {
                contentDescription = date.formatFullDateSpanish()
                selected = isSelected || isInRange
                selectionLabel?.let { stateDescription = it }
            }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .aspectRatio(1f, matchHeightConstraintsFirst = true)
                .padding(2.dp)
                .clip(shape)
                .background(
                    when {
                        isSelected -> LassoPrimary
                        showTodayHighlight -> LassoSecondaryLight.copy(alpha = 0.5f)
                        else -> Color.Transparent
                    }
                )
                .then(
                    if (showTodayHighlight) Modifier.border(1.dp, LassoSecondaryDark, shape)
                    else Modifier
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                color = if (isSelected) LassoOnPrimary else LassoTextPrimary,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                fontSize = 14.sp,
            )
        }
    }
}

@Composable
internal fun CalendarPickerActions(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    canConfirm: Boolean = true,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        TextButton(
            onClick = onDismiss,
            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
            colors = ButtonDefaults.textButtonColors(
                containerColor = Color.Transparent,
                contentColor = LassoGray,
            ),
        ) {
            Text("Cancelar", fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.width(12.dp))
        Button(
            onClick = onConfirm,
            enabled = canConfirm,
            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = LassoPrimary,
                contentColor = LassoOnPrimary,
            ),
        ) {
            Text("Aplicar", fontWeight = FontWeight.SemiBold)
        }
    }
}
