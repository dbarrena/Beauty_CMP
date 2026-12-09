package com.lasso.lassoapp.screens.product_catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lasso.lassoapp.data.remote.LassoApi
import com.lasso.lassoapp.model.LassoItem
import com.lasso.lassoapp.model.Product
import com.lasso.lassoapp.model.ProductCategory
import com.lasso.lassoapp.model.Service
import com.lasso.lassoapp.screens.utils.RequestFailure
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ProductCatalogViewModel(
    private val lassoApi: LassoApi,
) : ViewModel() {
    private val _state = MutableStateFlow(ProductCatalogState())
    val state: StateFlow<ProductCatalogState> = _state.asStateFlow()

    init {
        refreshAll()
    }

    fun setSelectedTab(tab: ProductCatalogTab) {
        _state.value = _state.value.copy(selectedTab = tab)
    }

    fun refreshAll() {
        refreshProductServices()
        refreshCategories()
    }

    fun refreshProductServices() {
        _state.value = _state.value.copy(
            productsServices = _state.value.productsServices.copy(isLoading = true, loadFailure = null),
        )
        viewModelScope.launch {
            try {
                val items = lassoApi.getProducts() + lassoApi.getServices()
                _state.value = _state.value.copy(
                    productsServices = _state.value.productsServices.copy(
                        availableItems = items,
                        filteredItems = applySearch(items, _state.value.productsServices.searchQuery),
                        isLoading = false,
                    ),
                    categories = _state.value.categories.copy(
                        categoryItemCounts = buildCategoryCounts(_state.value.categories.availableItems, items),
                    ),
                )
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _state.value = _state.value.copy(productsServices = _state.value.productsServices.copy(
                    isLoading = false, loadFailure = RequestFailure("No se pudieron cargar los productos y servicios."),
                ))
            }
        }
    }

    fun refreshCategories() {
        _state.value = _state.value.copy(
            categories = _state.value.categories.copy(isLoading = true, loadFailure = null),
        )
        viewModelScope.launch {
            try {
                val categories = lassoApi.getProductCategories()
                _state.value = _state.value.copy(
                    categories = _state.value.categories.copy(
                        availableItems = categories,
                        categoryItemCounts = buildCategoryCounts(categories, _state.value.productsServices.availableItems),
                        isLoading = false,
                    ),
                )
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _state.value = _state.value.copy(categories = _state.value.categories.copy(
                    isLoading = false, loadFailure = RequestFailure("No se pudieron cargar las categorías."),
                ))
            }
        }
    }

    fun onProductServicesSearchChange(query: String) {
        val allItems = _state.value.productsServices.availableItems
        _state.value = _state.value.copy(
            productsServices = _state.value.productsServices.copy(
                searchQuery = query,
                filteredItems = applySearch(allItems, query),
            ),
        )
    }

    fun showProductServiceDialog(item: LassoItem? = null) {
        _state.value = _state.value.copy(
            productsServices = _state.value.productsServices.copy(
                isDialogDisplayed = true,
                selectedItem = item,
            ),
        )
    }

    fun hideProductServiceDialog() {
        _state.value = _state.value.copy(
            productsServices = _state.value.productsServices.copy(
                isDialogDisplayed = false,
                selectedItem = null,
            ),
        )
    }

    fun showDeleteProductServiceConfirmation(item: LassoItem) {
        _state.value = _state.value.copy(
            productsServices = _state.value.productsServices.copy(
                isDeleteConfirmationDisplayed = true,
                selectedItem = item,
            ),
        )
    }

    fun hideDeleteProductServiceConfirmation() {
        _state.value = _state.value.copy(
            productsServices = _state.value.productsServices.copy(
                isDeleteConfirmationDisplayed = false,
                selectedItem = null,
            ),
        )
    }

    fun deleteProductService() {
        val item = _state.value.productsServices.selectedItem ?: return
        if (_state.value.isDeleting) return
        viewModelScope.launch {
            _state.value = _state.value.copy(isDeleting = true, operationError = null)
            try {
                when (item) {
                    is Service -> lassoApi.disableService(item)
                    is Product -> lassoApi.disableProduct(item)
                }
                hideDeleteProductServiceConfirmation()
                refreshProductServices()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                hideDeleteProductServiceConfirmation()
                _state.value = _state.value.copy(operationError = error.message ?: "No se pudo desactivar el artículo")
            } finally {
                _state.value = _state.value.copy(isDeleting = false)
            }
        }
    }

    fun clearOperationError() {
        _state.value = _state.value.copy(operationError = null)
    }

    fun showCategoryDialog(item: ProductCategory? = null) {
        _state.value = _state.value.copy(
            categories = _state.value.categories.copy(
                isDialogDisplayed = true,
                selectedItem = item,
            ),
        )
    }

    fun hideCategoryDialog() {
        _state.value = _state.value.copy(
            categories = _state.value.categories.copy(
                isDialogDisplayed = false,
                selectedItem = null,
            ),
        )
    }

    fun onProductServiceSaved() {
        hideProductServiceDialog()
        refreshProductServices()
    }

    fun onCategorySaved() {
        hideCategoryDialog()
        refreshCategories()
    }

    private fun applySearch(items: List<LassoItem>, query: String): List<LassoItem> {
        if (query.isBlank()) return items
        return items.filter { item ->
            item.name.contains(query, ignoreCase = true)
        }
    }

    private fun buildCategoryCounts(
        categories: List<ProductCategory>,
        lassoItems: List<LassoItem>,
    ): Map<Int, Int> {
        val categoryIdCount = lassoItems
            .mapNotNull { it.categoryId }
            .groupingBy { it }
            .eachCount()

        return categories.associate { category ->
            val id = category.id ?: -1
            id to (categoryIdCount[id] ?: 0)
        }
    }
}
