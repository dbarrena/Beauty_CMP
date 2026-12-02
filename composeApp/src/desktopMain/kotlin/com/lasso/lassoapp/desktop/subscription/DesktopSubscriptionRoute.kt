package com.lasso.lassoapp.desktop.subscription

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalUriHandler
import com.lasso.lassoapp.data.remote.endpoints.SalesUsage
import com.lasso.lassoapp.model.room.Session
import io.ktor.client.HttpClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import java.awt.Frame
import java.awt.KeyboardFocusManager
import java.beans.PropertyChangeListener
import java.net.URI

@Composable
internal fun DesktopSubscriptionRoute(session: Session, onCalendar: () -> Unit, onLogout: suspend () -> Unit) {
    val client = koinInject<HttpClient>()
    val api = remember(client) { KtorDesktopBillingApi(client) }
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    var usage by remember { mutableStateOf<SalesUsage?>(null) }
    var status by remember { mutableStateOf<DesktopBillingStatus?>(null) }
    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    var revision by remember { mutableIntStateOf(0) }
    // Refresh authoritative membership when returning from the browser checkout/portal.
    DisposableEffect(Unit) {
        val manager = KeyboardFocusManager.getCurrentKeyboardFocusManager()
        val listener = PropertyChangeListener { event -> if (event.newValue is Frame) revision++ }
        manager.addPropertyChangeListener("activeWindow", listener)
        onDispose { manager.removePropertyChangeListener("activeWindow", listener) }
    }
    LaunchedEffect(revision) {
        loading = true
        error = null
        try {
            usage = api.usage()
            if (session.isAdmin) status = api.status()
        } catch (exception: CancellationException) { throw exception }
        catch (exception: Exception) { error = exception.message ?: "No se pudo cargar tu suscripción." }
        finally { loading = false }
    }
    fun openLink(url: String) {
        val uri = URI(url)
        require(uri.scheme == "https" && !uri.host.isNullOrBlank() && uri.userInfo == null) { "El enlace de pagos no es válido." }
        uriHandler.openUri(uri.toString())
    }
    DesktopSubscriptionScreen(session, usage, status, loading, busy, error, notice,
        onCalendar = onCalendar, onRefresh = { revision++ }, onLogout = {
            scope.launch {
                try { onLogout() }
                catch (exception: CancellationException) { throw exception }
                catch (exception: Exception) { error = exception.message ?: "No se pudo cerrar la sesión." }
            }
        },
        onPremium = {
            if (!busy && !loading) {
                busy = true
                error = null
                scope.launch {
                    try {
                        val link = if (status?.provider == "stripe") api.portal() else api.checkout()
                        openLink(link.url)
                        notice = "Completa el proceso en tu navegador. Al volver, actualizaremos tu suscripción."
                    } catch (exception: CancellationException) { throw exception }
                    catch (exception: Exception) { error = exception.message ?: "No se pudo abrir el pago. Inténtalo de nuevo." }
                    finally { busy = false }
                }
            }
        }, onContact = {
            try { uriHandler.openUri("https://www.lasso.mx") }
            catch (exception: Exception) { error = "No se pudo abrir el sitio de contacto: www.lasso.mx" }
        })
}
