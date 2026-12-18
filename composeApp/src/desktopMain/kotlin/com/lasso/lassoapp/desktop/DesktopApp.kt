package com.lasso.lassoapp.desktop

import com.lasso.lassoapp.screens.pos.AppointmentPosDraft

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.lasso.lassoapp.data.local.session.SessionRepository
import com.lasso.lassoapp.model.room.Session
import com.lasso.lassoapp.data.remote.LassoApi
import com.lasso.lassoapp.screens.login.LoginScreen
import com.lasso.lassoapp.screens.sales.v2.SalesScreenV2
import com.lasso.lassoapp.ui.theme.*
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.FilterQuality
import com.lasso.lassoapp.desktop.calendar.DesktopCalendarScreen
import com.lasso.lassoapp.desktop.pos.DesktopPosScreen
import com.lasso.lassoapp.desktop.subscription.DesktopSubscriptionRoute
import com.lasso.lassoapp.desktop.subscription.DesktopTrialNoticeRoute
import lassoapp.composeapp.generated.resources.Res
import lassoapp.composeapp.generated.resources.lasso_desktop_login
import org.jetbrains.compose.resources.imageResource

@Composable
fun DesktopApp() {
    MaterialTheme(colorScheme = LightLassoColorScheme, typography = lassoTypography()) {
        val repository = koinInject<SessionRepository>()
        val api = koinInject<LassoApi>()
        val sessionRevision by repository.sessionChanges.collectAsState()
        LaunchedEffect(repository) { repository.refreshPermissions(api) }
        val scope = rememberCoroutineScope()
        var ready by remember { mutableStateOf(false) }
        var session by remember { mutableStateOf<Session?>(null) }
        var sessionError by remember { mutableStateOf<String?>(null) }
        var attempt by remember { mutableIntStateOf(0) }
        LaunchedEffect(attempt, sessionRevision) {
            try {
                session = repository.getSession()?.takeIf { it.token.isNotBlank() }
                sessionError = null
                ready = true
            } catch (exception: kotlinx.coroutines.CancellationException) {
                throw exception
            } catch (exception: Exception) {
                sessionError = exception.message ?: "No se pudo cargar la sesión."
            }
        }
        var trialNoticeDismissed by remember(session?.token, session?.partnerId, session?.employeeId) { mutableStateOf(false) }
        Surface(Modifier.fillMaxSize(), color = LassoPageBackground) {
            if (!ready) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (sessionError == null) CircularProgressIndicator() else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(sessionError.orEmpty(), color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = { attempt++ }) { Text("Reintentar") }
                    }
                }
            } else key(session?.accessKey) {
                val currentSession = session
                if (currentSession == null) {
                    WithDesktopViewModelStore {
                        Box(Modifier.fillMaxSize().background(LassoPageBackground), contentAlignment = Alignment.Center) {
                            Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), color = LassoSurface,
                                modifier = Modifier.width(460.dp).fillMaxHeight(.88f)) {
                                LoginScreen(onRegister = {}, showRegistration = false,
                                    logo = { modifier -> Image(imageResource(Res.drawable.lasso_desktop_login),
                                        "Lasso Logo", modifier, filterQuality = FilterQuality.Medium) }, onLoginSuccess = {
                                    scope.launch { session = repository.getSession() }
                                })
                            }
                        }
                    }
                } else DesktopWorkspace(currentSession, showTrialNotice = !trialNoticeDismissed,
                    onDismissTrialNotice = { trialNoticeDismissed = true }, onLogout = {
                    repository.removeSession()
                    session = null
                })
            }
        }
    }
}

@Composable
private fun WithDesktopViewModelStore(content: @Composable () -> Unit) {
    val owner = remember { object : ViewModelStoreOwner { override val viewModelStore = ViewModelStore() } }
    DisposableEffect(owner) { onDispose { owner.viewModelStore.clear() } }
    CompositionLocalProvider(LocalViewModelStoreOwner provides owner, content = content)
}

@Composable
private fun DesktopWorkspace(
    session: Session, showTrialNotice: Boolean, onDismissTrialNotice: () -> Unit, onLogout: suspend () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var destination by remember { mutableStateOf(DesktopDestination.Calendar) }
    val screenState = rememberSaveableStateHolder()
    val screenOwners = remember {
        DesktopDestination.entries.associateWith {
            object : ViewModelStoreOwner { override val viewModelStore = ViewModelStore() }
        }
    }
    DisposableEffect(screenOwners) {
        onDispose { screenOwners.values.forEach { it.viewModelStore.clear() } }
    }
    var appointmentPosDraft by remember { mutableStateOf<AppointmentPosDraft?>(null) }
    if (showTrialNotice) DesktopTrialNoticeRoute(
        onDismiss = onDismissTrialNotice,
        onPremium = { onDismissTrialNotice(); destination = DesktopDestination.Subscription },
    )
    Row(Modifier.fillMaxSize()) {
        DesktopNavigationRail(destination, canViewSales = session.canViewSales, onSelect = { destination = it })
        Box(Modifier.weight(1f).fillMaxHeight()) {
            screenState.SaveableStateProvider(destination.name) {
                CompositionLocalProvider(LocalViewModelStoreOwner provides screenOwners.getValue(destination)) {
                    when (destination) {
                        DesktopDestination.Calendar -> DesktopCalendarScreen(
                            session, onLogout,
                            onSubscription = { destination = DesktopDestination.Subscription },
                            onOpenPos = { draft ->
                                appointmentPosDraft = draft
                                destination = DesktopDestination.PointOfSale
                            })
                        DesktopDestination.PointOfSale -> DesktopPosScreen(appointmentPosDraft, onAppointmentLoaded = { appointmentPosDraft = null })
                        DesktopDestination.Sales -> SalesScreenV2(onBack = { destination = DesktopDestination.Calendar })
                        DesktopDestination.More -> DesktopMoreRoute(
                            canViewClients = session.canViewClients,
                            onLoggedOut = { scope.launch { onLogout() } },
                            onBranchChanged = { destination = DesktopDestination.Calendar },
                        )
                        DesktopDestination.Subscription -> DesktopSubscriptionRoute(
                            session,
                            onCalendar = { destination = DesktopDestination.Calendar },
                        )
                    }
                }
            }
        }
    }
}
