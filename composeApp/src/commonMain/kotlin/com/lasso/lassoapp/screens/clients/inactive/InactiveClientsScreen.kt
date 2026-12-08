package com.lasso.lassoapp.screens.clients.inactive

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lasso.lassoapp.model.AppointmentServiceSummary
import com.lasso.lassoapp.model.Client
import com.lasso.lassoapp.model.ClientActivity
import com.lasso.lassoapp.model.Service
import com.lasso.lassoapp.screens.calendar.dialog.AppointmentServiceField
import com.lasso.lassoapp.screens.clients.ClientListItem
import com.lasso.lassoapp.screens.product_catalog.dialog.search_service.SearchServiceDialog
import com.lasso.lassoapp.screens.product_catalog.products_services.ProductCatalogSearchBar
import com.lasso.lassoapp.ui.theme.LassoTextMuted
import com.lasso.lassoapp.ui.theme.LassoTextPrimary
import com.lasso.lassoapp.utils.buildWhatsAppUrl
import com.lasso.lassoapp.utils.formatMonthYearSpanish
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant
import lassoapp.composeapp.generated.resources.Res
import lassoapp.composeapp.generated.resources.whatsapp_icon
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun InactiveClientsScreen() {
    val viewModel = koinViewModel<InactiveClientsViewModel>()
    val state by viewModel.state.collectAsState()
    InactiveClientsScreenContent(
        state = state,
        onServiceSelected = viewModel::selectService,
        onFilterSelected = viewModel::selectFilter,
        onCustomPeriod = viewModel::applyCustomPeriod,
        onSearch = viewModel::search,
        onRetry = viewModel::reload,
        onRetryServices = viewModel::loadServices,
    )
}

@Composable
internal fun InactiveClientsScreenContent(
    state: InactiveClientsState,
    onServiceSelected: (Service?) -> Unit,
    onFilterSelected: (InactiveClientsFilter) -> Unit,
    onCustomPeriod: (InactivityPeriod) -> Unit,
    onSearch: (String) -> Unit,
    onRetry: () -> Unit,
    onRetryServices: () -> Unit,
) {
    var showServices by rememberSaveable { mutableStateOf(false) }
    var showCustom by rememberSaveable { mutableStateOf(false) }
    val clients = state.filteredClients

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Column {
                    Text(
                        "Clientes inactivos",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold, fontSize = 24.sp),
                        color = LassoTextPrimary,
                    )
                    Text("Encuentra clientes para volver a conectar",
                        style = MaterialTheme.typography.bodyMedium, color = LassoTextMuted)
                }
            }
            item {
                Surface(shape = RoundedCornerShape(16.dp), color = Color.White) {
                    Column(Modifier.padding(16.dp)) {
                        AppointmentServiceField(
                            selectedServices = state.selectedService?.let { service ->
                                listOf(AppointmentServiceSummary(service.id!!, service.name))
                            }.orEmpty(),
                            enabled = !state.servicesLoading,
                            onSearchClick = { showServices = true },
                            onServiceRemoved = { onServiceSelected(null) },
                            label = "Servicio",
                            searchPlaceholder = if (state.servicesLoading) "Cargando servicios..." else "Cualquiera",
                            showSearch = state.selectedService == null,
                        )
                        state.servicesError?.let { error ->
                            Text(error, color = MaterialTheme.colorScheme.error)
                            TextButton(onClick = onRetryServices) { Text("Reintentar servicios") }
                        }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tiempo sin actividad", fontWeight = FontWeight.SemiBold, color = LassoTextPrimary)
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(InactiveClientsFilter.entries) { filter ->
                            FilterChip(
                                selected = state.filter == filter,
                                onClick = {
                                    if (filter == InactiveClientsFilter.Custom) showCustom = true
                                    else onFilterSelected(filter)
                                },
                                label = { Text(filter.label, maxLines = 1) },
                                shape = CircleShape,
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    labelColor = MaterialTheme.colorScheme.onSurface,
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                            )
                        }
                    }
                    val duration = if (state.filter == InactiveClientsFilter.Year) "1 año" else state.period.description
                    Text(
                        text = if (state.selectedService == null) "Sin citas ni compras durante $duration."
                            else "Sin citas ni compras de este servicio durante $duration.",
                        color = LassoTextMuted, style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            item {
                ProductCatalogSearchBar(
                    searchQuery = state.searchQuery,
                    onSearchQueryChange = onSearch,
                )
            }
            when {
                state.isLoading -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                state.error != null -> item {
                    Column {
                        Text(state.error, color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = onRetry) { Text("Reintentar") }
                    }
                }
                else -> {
                    item {
                        Text("${clients.size} ${if (clients.size == 1) "cliente" else "clientes"}",
                            fontWeight = FontWeight.SemiBold, color = LassoTextPrimary)
                    }
                    if (clients.isEmpty()) item {
                        Text(
                            if (state.searchQuery.isNotBlank()) "No encontramos clientes con esa búsqueda."
                            else "No hay clientes inactivos para estos filtros.",
                            color = LassoTextMuted, modifier = Modifier.padding(vertical = 24.dp),
                        )
                    }
                    items(clients, key = Client::id) { client ->
                        ClientListItem(
                            client = client,
                            trailingContent = { InactiveClientWhatsApp(client) },
                            supportingContent = client.lastActivity?.let { activity ->
                                { InactiveClientHistory(activity) }
                            },
                        )
                    }
                }
            }
        }
    }
    if (showServices) {
        SearchServiceDialog(
            services = state.services,
            onDismiss = { showServices = false },
            onServiceSelected = { onServiceSelected(it); showServices = false },
        )
    }
    if (showCustom) {
        CustomInactivityPeriodDialog(
            initial = state.customPeriod,
            serviceSelected = state.selectedService != null,
            onDismiss = { showCustom = false },
            onConfirm = { onCustomPeriod(it); showCustom = false },
        )
    }
}

@Composable
private fun InactiveClientHistory(activity: ClientActivity) {
    val date = Instant.fromEpochMilliseconds(activity.date)
        .toLocalDateTime(TimeZone.currentSystemDefault()).date
    val label = when (activity.type) {
        "appointment" -> "Última cita"
        "sale" -> "Última compra"
        else -> "Última actividad"
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            "$label · ${date.day} de ${date.formatMonthYearSpanish()}",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = LassoTextPrimary,
        )
        if (activity.items.isEmpty()) {
            Text("Sin detalle de servicios o productos", style = MaterialTheme.typography.bodySmall, color = LassoTextMuted)
        }
        activity.items.forEach { item ->
            val itemLabel = when (item.itemType) {
                "service" -> "Servicio"
                "product" -> "Producto"
                else -> "Artículo"
            }
            Text(
                "$itemLabel: ${item.name?.takeIf { it.isNotBlank() } ?: "Nombre no disponible"}",
                style = MaterialTheme.typography.bodySmall,
                color = LassoTextMuted,
            )
        }
    }
}

@Composable
private fun InactiveClientWhatsApp(client: Client) {
    val url = client.phone?.let { buildWhatsAppUrl(it, "hola ${client.name}") } ?: return
    val uriHandler = LocalUriHandler.current
    val whatsAppGreen = Color(0xFF25D366)
    OutlinedButton(
        onClick = { uriHandler.openUri(url) },
        modifier = Modifier.size(48.dp),
        shape = CircleShape,
        border = BorderStroke(1.dp, whatsAppGreen),
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = whatsAppGreen),
    ) {
        Icon(painterResource(Res.drawable.whatsapp_icon), contentDescription = "Abrir WhatsApp con ${client.name}",
            modifier = Modifier.size(24.dp))
    }
}
