package com.lasso.lassoapp.screens.utils

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Each failed attempt can show a snackbar even when the message is the same. */
class RequestFailure(val message: String)

@Composable
internal fun RequestFailureSnackbar(
    failure: RequestFailure?,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
) {
    val snackbar = remember { SnackbarHostState() }
    val retry by rememberUpdatedState(onRetry)
    LaunchedEffect(failure) {
        if (failure != null) {
            val canRetry = retry != null
            val result = snackbar.showSnackbar(
                message = failure.message,
                actionLabel = if (canRetry) "Reintentar" else null,
                withDismissAction = true,
                duration = if (canRetry) SnackbarDuration.Indefinite else SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) retry?.invoke()
        }
    }
    SnackbarHost(snackbar, modifier.widthIn(max = 560.dp).fillMaxWidth().padding(8.dp))
}

@Composable
internal fun RequestFailureOverlay(
    failure: RequestFailure?,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(modifier.fillMaxSize()) {
        content()
        RequestFailureSnackbar(failure, Modifier.align(Alignment.BottomCenter), onRetry)
    }
}
