// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.SellerProductEntity
import com.example.data.local.UserSession
import com.example.data.repository.SellerProductDraft
import com.example.data.repository.SellerRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SellerUiState(
    val isSyncing: Boolean = false,
    val isSaving: Boolean = false,
    val toastMessage: String? = null,
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class SellerViewModel(private val repository: SellerRepository) : ViewModel() {

    private val activeSellerId = MutableStateFlow("")

    val products: StateFlow<List<SellerProductEntity>> = activeSellerId
        .flatMapLatest { sellerId ->
            if (sellerId.isBlank()) flowOf(emptyList()) else repository.observeProducts(sellerId)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _uiState = MutableStateFlow(SellerUiState())
    val uiState: StateFlow<SellerUiState> = _uiState.asStateFlow()

    fun bindSeller(session: UserSession?) {
        val nextId = if (session != null && session.isSeller) session.userId else ""
        if (activeSellerId.value != nextId) {
            activeSellerId.value = nextId
            if (nextId.isNotBlank() && session != null) {
                syncProducts(session, silent = true)
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(toastMessage = null, errorMessage = null) }
    }

    fun syncProducts(session: UserSession, silent: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true, errorMessage = if (silent) it.errorMessage else null) }
            repository.syncProductsFromServer(session).fold(
                onSuccess = { count ->
                    _uiState.update {
                        it.copy(
                            isSyncing = false,
                            toastMessage = if (silent) it.toastMessage else "Shop inventory synced ($count item${if (count == 1) "" else "s"})."
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSyncing = false,
                            errorMessage = if (silent) it.errorMessage else (err.message ?: "Sync failed.")
                        )
                    }
                }
            )
        }
    }

    fun saveProduct(
        session: UserSession,
        draft: SellerProductDraft,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null, toastMessage = null) }
            repository.saveProduct(session, draft).fold(
                onSuccess = { saved ->
                    val syncNote = if (saved.isSynced) "Published to directory." else "Saved offline (will sync online)."
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            toastMessage = "${saved.name} saved • $syncNote"
                        )
                    }
                    onSaved()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isSaving = false, errorMessage = err.message ?: "Could not save product.")
                    }
                }
            )
        }
    }

    fun quickUpdateProduct(
        session: UserSession,
        product: SellerProductEntity,
        priceNgn: Double,
        stockQuantity: Int,
        isAvailable: Boolean,
        isNegotiable: Boolean,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null, toastMessage = null) }
            repository.quickUpdateProduct(session, product, priceNgn, stockQuantity, isAvailable, isNegotiable).fold(
                onSuccess = { saved ->
                    val syncNote = if (saved.isSynced) "Synced online." else "Saved offline."
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            toastMessage = "Updated ${saved.name} • $syncNote"
                        )
                    }
                    onDone()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isSaving = false, errorMessage = err.message ?: "Could not update product.")
                    }
                }
            )
        }
    }

    fun toggleAvailability(session: UserSession, product: SellerProductEntity, newAvailable: Boolean) {
        quickUpdateProduct(
            session = session,
            product = product,
            priceNgn = product.priceNgn,
            stockQuantity = product.stockQuantity,
            isAvailable = newAvailable,
            isNegotiable = product.isNegotiable
        )
    }

    fun deleteProduct(session: UserSession, product: SellerProductEntity) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null, toastMessage = null) }
            repository.deleteProduct(session, product).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(isSaving = false, toastMessage = "Removed ${product.name}.")
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isSaving = false, errorMessage = err.message ?: "Could not remove product.")
                    }
                }
            )
        }
    }

    class Factory(private val repository: SellerRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SellerViewModel(repository) as T
        }
    }
}
