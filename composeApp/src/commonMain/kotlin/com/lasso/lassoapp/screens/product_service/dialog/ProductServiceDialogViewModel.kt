package com.lasso.lassoapp.screens.product_service.dialog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lasso.lassoapp.data.remote.LassoApi
import com.lasso.lassoapp.model.Product
import com.lasso.lassoapp.model.ProductCategory
import com.lasso.lassoapp.model.Service
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ProductServiceDialogViewModel(
    private val lassoApi: LassoApi
) : ViewModel() {
    private val _state = MutableStateFlow(ProductDialogState())
    val state: StateFlow<ProductDialogState> = _state.asStateFlow()

    init {
        getProductCategories()
    }

    fun registerProduct(product: Product) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            try {
                val registeredProduct = lassoApi.registerProduct(product)
                _state.value = _state.value.copy(registeredProduct = registeredProduct, isLoading = false)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _state.value = _state.value.copy(isLoading = false, error = error.message ?: "No se pudo guardar el producto")
            }
        }
    }

    fun registerService(service: Service) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            try {
                val registeredService = lassoApi.registerService(service)
                _state.value = _state.value.copy(registeredService = registeredService, isLoading = false)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _state.value = _state.value.copy(isLoading = false, error = error.message ?: "No se pudo guardar el servicio")
            }
        }
    }

    fun editProduct(product: Product) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            try {
                val registeredProduct = lassoApi.editProduct(product)
                _state.value = _state.value.copy(editedProduct = registeredProduct, isLoading = false)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _state.value = _state.value.copy(isLoading = false, error = error.message ?: "No se pudo actualizar el producto")
            }
        }
    }

    fun editService(service: Service) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)
            try {
                val registeredService = lassoApi.editService(service)
                _state.value = _state.value.copy(editedService = registeredService, isLoading = false)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _state.value = _state.value.copy(isLoading = false, error = error.message ?: "No se pudo actualizar el servicio")
            }
        }
    }

    fun resetState() {
        _state.value = _state.value.copy(
            isLoading = false,
            registeredProduct = null,
            registeredService = null,
            editedProduct = null,
            editedService = null,
            error = null,
            dialogType = DialogType.SERVICE
        )
    }

    fun updateDialogType(type: DialogType) {
        _state.value = _state.value.copy(
            dialogType = type
        )
    }

    fun getProductCategories() {
        viewModelScope.launch {
            try {
                val categories = lassoApi.getProductCategories()
                _state.value = _state.value.copy(productCategories = categories)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _state.value = _state.value.copy(error = "No se pudieron cargar las categorías.")
            }
        }
    }
}

data class ProductDialogState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val productCategories: List<ProductCategory> = emptyList(),
    val registeredProduct: Product? = null,
    val registeredService: Service? = null,
    val editedProduct: Product? = null,
    val editedService: Service? = null,
    val dialogType: DialogType = DialogType.SERVICE
)

enum class DialogType {
    SERVICE, PRODUCT
}
