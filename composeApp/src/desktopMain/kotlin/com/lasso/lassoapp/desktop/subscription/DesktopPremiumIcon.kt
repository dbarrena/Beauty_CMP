package com.lasso.lassoapp.desktop.subscription

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import lassoapp.composeapp.generated.resources.Res
import lassoapp.composeapp.generated.resources.lasso_subscription_crown
import org.jetbrains.compose.resources.painterResource

@Composable
internal fun DesktopPremiumIcon(tint: Color, modifier: Modifier = Modifier, description: String? = null) {
    Icon(painterResource(Res.drawable.lasso_subscription_crown), description, modifier, tint)
}
