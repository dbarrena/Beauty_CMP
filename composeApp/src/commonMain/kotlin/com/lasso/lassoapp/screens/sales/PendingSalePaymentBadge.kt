package com.lasso.lassoapp.screens.sales

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lasso.lassoapp.ui.theme.LassoSecondaryLight

@Composable
internal fun PendingSalePaymentBadge(label: String) {
    Surface(color = LassoSecondaryLight, shape = RoundedCornerShape(4.dp)) {
        Text(
            label,
            fontSize = 12.sp,
            color = Color(0xFF805400),
            modifier = Modifier.padding(horizontal = 5.dp),
        )
    }
}
