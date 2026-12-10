package com.lasso.lassoapp.desktop.pos

import com.lasso.lassoapp.screens.pos.AppointmentPosDraft

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lasso.lassoapp.desktop.DesktopLassoLogo
import com.lasso.lassoapp.screens.pos.PosModelState
import com.lasso.lassoapp.screens.pos.PosViewModel
import com.lasso.lassoapp.screens.pos.SelectedPosItem
import com.lasso.lassoapp.screens.pos.v2.bottom_sheet.PosCheckoutBar
import com.lasso.lassoapp.screens.pos.v2.bottom_sheet.cart.PosCartLine
import com.lasso.lassoapp.screens.pos.v2.catalog.PosCatalogItemCard
import com.lasso.lassoapp.screens.pos.v2.catalog.PosCatalogLoadingCard
import com.lasso.lassoapp.screens.pos.v2.checkout_dialog.CheckoutDialogScreenV2
import com.lasso.lassoapp.screens.pos.v2.checkout_dialog.CheckoutDialogViewModelV2
import com.lasso.lassoapp.screens.pos.v2.header.PosHeader
import com.lasso.lassoapp.screens.pos.v2.search_bar.PosSearchFilterBar
import com.lasso.lassoapp.screens.product_catalog.dialog.new.NewProductServiceDialog
import com.lasso.lassoapp.screens.utils.DialogContentScaffold
import com.lasso.lassoapp.screens.utils.LassoDialogFrame
import com.lasso.lassoapp.screens.utils.rememberLoadingShimmer
import com.lasso.lassoapp.screens.utils.RequestFailureSnackbar
import com.lasso.lassoapp.ui.theme.*
import org.koin.compose.viewmodel.koinViewModel

/** Desktop shares the mobile sale state and checkout; only the workspace layout differs. */
@Composable
internal fun DesktopPosScreen(
    appointmentDraft: AppointmentPosDraft? = null,
    onAppointmentLoaded: () -> Unit = {}
) {
    val viewModel = koinViewModel<PosViewModel>()
    val checkoutViewModel = koinViewModel<CheckoutDialogViewModelV2>()
    val state by viewModel.state.collectAsState()
    val checkoutState by checkoutViewModel.state.collectAsState()
    var checkoutOpen by rememberSaveable { mutableStateOf(false) }
    var newItemOpen by remember { mutableStateOf(false) }
    var clearOpen by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val grid = rememberLazyGridState()
    val items = viewModel.filteredCatalogItems()

    LaunchedEffect(appointmentDraft, checkoutState.isSubmitting, checkoutState.completion?.id) {
        appointmentDraft?.let {
            if (checkoutViewModel.prepareAppointmentCheckout()) {
                checkoutOpen = false
                viewModel.initializeFromAppointment(it)
                onAppointmentLoaded()
            }
        }
    }
    LaunchedEffect(checkoutState.completion?.id) {
        checkoutState.completion?.let { completed ->
            viewModel.removeSubmittedItems(completed.items)
            checkoutViewModel.acknowledgeCompletion(completed.id, checkoutOpen)
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val cartWidth = (maxWidth * .38f).coerceIn(320.dp, 440.dp)
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().height(80.dp).padding(horizontal = 28.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DesktopLassoLogo(Modifier.width(110.dp).height(40.dp))
            }
            Row(
                Modifier.weight(1f).padding(start = 28.dp, end = 20.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    PosHeader(onNuevoClick = { newItemOpen = true })
                    Spacer(Modifier.height(16.dp))
                    PosSearchFilterBar(
                        state.searchQuery, viewModel::setSearchQuery, state.categories,
                        state.catalogFilter, viewModel::setCatalogFilter
                    )
                    Text(
                        "Productos y servicios", style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                    Box(Modifier.weight(1f)) {
                        val shimmer =
                            if (state.isAvailableItemsLoading) rememberLoadingShimmer() else null
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(180.dp),
                            state = grid,
                            modifier = Modifier.fillMaxSize().padding(end = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = 12.dp)
                        ) {
                            when {
                                shimmer != null -> items(12) { PosCatalogLoadingCard(shimmer) }
                                items.isEmpty() && state.catalogFailure == null -> item(span = { GridItemSpan(maxLineSpan) }) {
                                    Column(
                                        Modifier.fillMaxWidth().padding(vertical = 48.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            "No hay artículos que coincidan con tu búsqueda",
                                            color = LassoGray
                                        )
                                        if (state.searchQuery.isNotEmpty() || state.catalogFilter != null) {
                                            TextButton(onClick = {
                                                viewModel.setSearchQuery(""); viewModel.setCatalogFilter(
                                                null
                                            )
                                            }) { Text("Limpiar filtros") }
                                        }
                                    }
                                }

                                else -> items(items, key = { "${it.id}-${it.type}" }) { item ->
                                    PosCatalogItemCard(
                                        item,
                                        onClick = {
                                            focus.clearFocus(); viewModel.addSelectedItem(item)
                                        })
                                }
                            }
                        }
                        VerticalScrollbar(
                            rememberScrollbarAdapter(grid),
                            Modifier.align(Alignment.CenterEnd).fillMaxHeight()
                        )
                    }
                }
                Box(Modifier.fillMaxHeight().width(cartWidth)) {
                    DesktopPosCart(
                        state, onClear = { clearOpen = true }, onEdit = viewModel::selectItemToEdit,
                        onRemove = viewModel::removeItem, onCheckout = { checkoutOpen = true })
                }
            }
        }
        RequestFailureSnackbar(state.catalogFailure, Modifier.align(Alignment.BottomCenter), onRetry = viewModel::getAvailableItems)
    }
    if (checkoutOpen) CheckoutDialogScreenV2(
        state.totalPrice,
        state.selectedPosItems,
        initialClient = state.appointmentClient
    ) {
        checkoutOpen = false
        checkoutViewModel.dismissCheckout()
    }
    state.selectedItemToEdit?.let { item ->
        DesktopPosEditDialog(item, onDismiss = viewModel::restartSelectedItemToEdit, onSave = {
            viewModel.updateSelectedItem(it)
            viewModel.restartSelectedItemToEdit()
        })
    }
    if (newItemOpen) NewProductServiceDialog(
        categories = state.categories,
        onDismiss = { newItemOpen = false }) {
        newItemOpen = false
        viewModel.addSelectedItem(it)
        viewModel.getAvailableItems()
    }
    if (clearOpen) AlertDialog(
        onDismissRequest = { clearOpen = false },
        title = { Text("¿Limpiar carrito?") },
        text = { Text("Se eliminarán todos los artículos de esta venta.") },
        confirmButton = {
            TextButton(onClick = {
                viewModel.restartPos(); clearOpen = false
            }) { Text("Limpiar") }
        },
        dismissButton = { TextButton(onClick = { clearOpen = false }) { Text("Cancelar") } })
}

@Composable
private fun DesktopPosCart(
    state: PosModelState, onClear: () -> Unit, onEdit: (SelectedPosItem) -> Unit,
    onRemove: (SelectedPosItem) -> Unit, onCheckout: () -> Unit
) {
    val list = rememberLazyListState()
    LaunchedEffect(state.selectedPosItems.size) {
        if (state.selectedPosItems.isNotEmpty()) list.animateScrollToItem(state.selectedPosItems.lastIndex)
    }
    Surface(
        Modifier.fillMaxSize(), shape = RoundedCornerShape(24.dp), color = LassoSurface,
        border = BorderStroke(1.dp, LassoOutlineHairline)
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Carrito (${state.selectedPosItems.sumOf { it.quantity }})",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onClear, enabled = state.selectedPosItems.isNotEmpty()) {
                    Text(
                        "Limpiar",
                        color = if (state.selectedPosItems.isEmpty()) LassoTextMuted else LassoTertiaryDark
                    )
                }
            }
            HorizontalDivider(Modifier.padding(top = 8.dp, bottom = 16.dp), color = LassoDivider)
            if (state.selectedPosItems.isEmpty()) {
                Column(
                    Modifier.weight(1f).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Default.ShoppingCart,
                        null,
                        tint = LassoPrimary,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(Modifier.height(16.dp))
                    Text("Tu carrito está vacío", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Selecciona productos o servicios\npara comenzar una venta.",
                        color = LassoGray,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            } else {
                Text(
                    "Haz clic en un artículo para editar precio o cantidad.",
                    color = LassoGray,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                Box(Modifier.weight(1f)) {
                    LazyColumn(
                        Modifier.fillMaxSize().padding(end = 10.dp),
                        state = list,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.selectedPosItems, key = { it.instanceId }) { item ->
                            PosCartLine(
                                item,
                                onClick = { onEdit(item) },
                                onRemove = { onRemove(item) })
                        }
                    }
                    VerticalScrollbar(
                        rememberScrollbarAdapter(list),
                        Modifier.align(Alignment.CenterEnd).fillMaxHeight()
                    )
                }
            }
            HorizontalDivider(Modifier.padding(vertical = 20.dp), color = LassoDivider)
            PosCheckoutBar(
                state.totalPrice,
                onCheckout,
                enabled = state.selectedPosItems.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun DesktopPosEditDialog(
    item: SelectedPosItem,
    onDismiss: () -> Unit,
    onSave: (SelectedPosItem) -> Unit
) {
    var quantity by remember(item) { mutableStateOf(item.quantity.toString()) }
    var price by remember(item) { mutableStateOf(item.price.toString()) }
    val parsedQuantity = quantity.toIntOrNull()
    val parsedPrice = price.toDoubleOrNull()
    val quantityValid = parsedQuantity != null && parsedQuantity > 0
    val priceValid = parsedPrice != null && parsedPrice.isFinite() && parsedPrice >= 0

    LassoDialogFrame(onDismiss = onDismiss, shape = RoundedCornerShape(16.dp)) {
        DialogContentScaffold(
            onClose = onDismiss,
            header = {
                Text(
                    "Editar selección",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
            },
            actions = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (quantityValid && priceValid) {
                                onSave(item.copy(quantity = parsedQuantity, price = parsedPrice))
                            }
                        },
                        enabled = quantityValid && priceValid,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        Text("Confirmar cambios", fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    ) {
                        Text("Cancelar", fontWeight = FontWeight.SemiBold)
                    }
                }
            },
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    item.lassoItem.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                DesktopPosEditField(
                    label = "Cantidad",
                    value = quantity,
                    onValueChange = { quantity = it },
                    isError = !quantityValid,
                )
                DesktopPosEditField(
                    label = "Precio",
                    value = price,
                    onValueChange = { price = it },
                    isError = !priceValid,
                )
            }
        }
    }
}

@Composable
private fun DesktopPosEditField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    isError: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.clearAndSetSemantics {},
        )
        TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
            singleLine = true,
            isError = isError,
            shape = RoundedCornerShape(20.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = colors.surfaceVariant,
                unfocusedContainerColor = colors.surfaceVariant,
                errorContainerColor = colors.surfaceVariant,
                unfocusedIndicatorColor = Color.Transparent,
            ),
        )
    }
}
