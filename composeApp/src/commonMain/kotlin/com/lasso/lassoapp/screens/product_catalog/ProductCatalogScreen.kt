package com.lasso.lassoapp.screens.product_catalog

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import com.lasso.lassoapp.screens.utils.DestructiveConfirmationDialog
import com.lasso.lassoapp.screens.product_catalog.dialog.edit.EditProductServiceDialog
import com.lasso.lassoapp.screens.product_catalog.dialog.new.NewProductServiceDialog
import com.lasso.lassoapp.screens.product_categories.dialog.ProductCategoryModal
import com.lasso.lassoapp.screens.utils.RequestFailureOverlay
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ProductCatalogScreen() {
    val viewModel = koinViewModel<ProductCatalogViewModel>()
    val state = viewModel.state.collectAsState()

    val loadFailure = state.value.productsServices.loadFailure ?: state.value.categories.loadFailure
    RequestFailureOverlay(loadFailure, onRetry = viewModel::refreshAll) {
        ProductCatalogContent(
            state = state.value,
            onSelectTab = viewModel::setSelectedTab,
            onProductsSearchChange = viewModel::onProductServicesSearchChange,
            onAddProductService = { viewModel.showProductServiceDialog() },
            onEditClick = viewModel::showProductServiceDialog,
            onAddCategory = { viewModel.showCategoryDialog() },
            onCategoryClick = viewModel::showCategoryDialog,
            onDelete = viewModel::showDeleteProductServiceConfirmation,
        )
    }

    if (state.value.productsServices.isDeleteConfirmationDisplayed) {
        DestructiveConfirmationDialog(
            title = "Eliminar producto/servicio",
            message = "¿Estás seguro de que quieres eliminar este producto o servicio? Esta acción no se puede deshacer.",
            confirmLabel = "Eliminar",
            onDismiss = viewModel::hideDeleteProductServiceConfirmation,
            onConfirm = viewModel::deleteProductService
        )
    }

    if (state.value.productsServices.isDialogDisplayed) {
        val selectedItem = state.value.productsServices.selectedItem
        if (selectedItem != null) {
            EditProductServiceDialog(
                lassoItem = selectedItem,
                categories = state.value.categories.availableItems,
                onDismiss = viewModel::hideProductServiceDialog,
                onResult = { viewModel.onProductServiceSaved() }
            )
        } else {
            NewProductServiceDialog(
                categories = state.value.categories.availableItems,
                onDismiss = viewModel::hideProductServiceDialog,
                onResult = { viewModel.onProductServiceSaved() }
            )
        }
    }

    if (state.value.categories.isDialogDisplayed) {
        ProductCategoryModal(
            productCategory = state.value.categories.selectedItem,
            onDismiss = viewModel::hideCategoryDialog,
        ) {
            viewModel.onCategorySaved()
        }
    }

    state.value.operationError?.let { error ->
        AlertDialog(
            onDismissRequest = viewModel::clearOperationError,
            title = { Text("No se pudo desactivar") },
            text = { Text(error) },
            confirmButton = {
                TextButton(onClick = viewModel::clearOperationError) { Text("Aceptar") }
            },
        )
    }
}
