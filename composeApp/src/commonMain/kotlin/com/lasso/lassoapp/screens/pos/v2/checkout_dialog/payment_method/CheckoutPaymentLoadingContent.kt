package com.lasso.lassoapp.screens.pos.v2.checkout_dialog.payment_method

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lasso.lassoapp.screens.pos.v2.checkout_dialog.CheckoutDialogLayout
import com.lasso.lassoapp.screens.utils.rememberLoadingShimmer
import com.lasso.lassoapp.ui.theme.LassoSurfaceVariant
import com.lasso.lassoapp.ui.theme.LassoTextMuted

@Composable
internal fun CheckoutPaymentLoadingContent(title: String, onClose: () -> Unit) {
    val shimmer = rememberLoadingShimmer()
    CheckoutDialogLayout(
        onClose = onClose,
        modifier = Modifier.testTag("sale-payment-loading").semantics {
            contentDescription = "Cargando métodos de pago"
            liveRegion = LiveRegionMode.Polite
        },
        header = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 48.dp)
                        .heightIn(min = 48.dp).wrapContentHeight(Alignment.CenterVertically))
                Spacer(Modifier.height(4.dp))
                Text("Total a cobrar", color = LassoTextMuted, fontSize = 14.sp, lineHeight = 20.sp)
                Spacer(Modifier.height(8.dp))
                Box(Modifier.width(160.dp).height(48.dp).background(shimmer, RoundedCornerShape(8.dp)))
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(CheckoutPaymentMethodTokens.gapBetweenRows)) {
            repeat(4) { index ->
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .height(if (index == 3) CheckoutPaymentMethodTokens.rowHeightMultiples else CheckoutPaymentMethodTokens.rowHeightDefault)
                        .background(LassoSurfaceVariant, RoundedCornerShape(CheckoutPaymentMethodTokens.rowCornerRadius))
                        .padding(horizontal = CheckoutPaymentMethodTokens.rowHorizontalPadding),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Box(Modifier.size(CheckoutPaymentMethodTokens.iconCircleSize).background(shimmer, CircleShape))
                    Box(Modifier.weight(1f).height(16.dp).background(shimmer, RoundedCornerShape(4.dp)))
                    Box(Modifier.width(12.dp).height(20.dp).background(shimmer, RoundedCornerShape(4.dp)))
                }
            }
        }
    }
}
