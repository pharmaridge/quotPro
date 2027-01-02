// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ToolListingEntity
import com.example.data.local.UserSession
import com.example.data.repository.PublicToolListingItem
import com.example.data.repository.ToolListingDraft
import com.example.data.repository.ToolListingRepository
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

data class ToolMarketUiState(
    val isLoadingMarket: Boolean = false,
    val isSyncingMyTools: Boolean = false,
    val isSaving: Boolean = false,
    val isMarketLive: Boolean = false,
    val marketItems: List<PublicToolListingItem> = emptyList(),
    val typeFilter: String = "ALL", // ALL, LEASE, SALE
    val categoryFilter: String = "",
    val stateFilter: String = "",
    val lgaFilter: String = "",
    val availableOnly: Boolean = true,
    val searchQuery: String = "",
    val toastMessage: String? = null,
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class ToolMarketViewModel(
    private val repository: ToolListingRepository
) : ViewModel() {

    private val boundOwnerId = MutableStateFlow<String?>(null)
    private val _uiState = MutableStateFlow(ToolMarketUiState())
    val uiState: StateFlow<ToolMarketUiState> = _uiState.asStateFlow()

    val myTools: StateFlow<List<ToolListingEntity>> = boundOwnerId
        .flatMapLatest { ownerId ->
            if (ownerId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeMyTools(ownerId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun bindUser(session: UserSession) {
        if (boundOwnerId.value != session.userId) {
            boundOwnerId.value = session.userId
            syncMyTools(session, silent = true)
        }
    }

    fun refreshMarketplace(
        typeFilter: String = _uiState.value.typeFilter,
        categoryFilter: String = _uiState.value.categoryFilter,
        stateFilter: String = _uiState.value.stateFilter,
        lgaFilter: String = _uiState.value.lgaFilter,
        availableOnly: Boolean = _uiState.value.availableOnly,
        searchQuery: String = _uiState.value.searchQuery
    ) {
        _uiState.update {
            it.copy(
                isLoadingMarket = true,
                typeFilter = typeFilter,
                categoryFilter = categoryFilter,
                stateFilter = stateFilter,
                lgaFilter = lgaFilter,
                availableOnly = availableOnly,
                searchQuery = searchQuery,
                errorMessage = null
            )
        }
        viewModelScope.launch {
            val (items, isLive) = repository.browsePublicTools(
                listingType = typeFilter,
                category = categoryFilter.takeIf { it.isNotBlank() },
                state = stateFilter.takeIf { it.isNotBlank() },
                lga = lgaFilter.takeIf { it.isNotBlank() },
                availableOnly = availableOnly,
                search = searchQuery.takeIf { it.isNotBlank() }
            )
            _uiState.update {
                it.copy(
                    isLoadingMarket = false,
                    marketItems = items,
                    isMarketLive = isLive
                )
            }
        }
    }

    fun syncMyTools(session: UserSession, silent: Boolean = false) {
        _uiState.update {
            it.copy(
                isSyncingMyTools = true,
                errorMessage = if (silent) it.errorMessage else null
            )
        }
        viewModelScope.launch {
            val result = repository.syncMyToolsFromServer(session)
            result.onSuccess { count ->
                _uiState.update {
                    it.copy(
                        isSyncingMyTools = false,
                        toastMessage = if (silent) it.toastMessage else "Synced $count tool listing${if (count == 1) "" else "s"}."
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSyncingMyTools = false,
                        errorMessage = if (silent) null else (err.message ?: "Could not sync tools.")
                    )
                }
            }
        }
    }

    fun saveTool(
        session: UserSession,
        draft: ToolListingDraft,
        onSuccess: () -> Unit
    ) {
        _uiState.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            val result = repository.saveTool(session, draft)
            result.onSuccess { saved ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        toastMessage = if (saved.isSynced) "Published '${saved.toolName}' to Peer Tool Market." else "Saved '${saved.toolName}' offline (sync when online)."
                    )
                }
                refreshMarketplace()
                onSuccess()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = err.message ?: "Could not save tool listing."
                    )
                }
            }
        }
    }

    fun toggleAvailability(session: UserSession, tool: ToolListingEntity, available: Boolean) {
        viewModelScope.launch {
            repository.toggleAvailability(session, tool, available)
            _uiState.update {
                it.copy(
                    toastMessage = if (available) "'${tool.toolName}' marked available." else "'${tool.toolName}' paused."
                )
            }
            refreshMarketplace()
        }
    }

    fun deleteTool(session: UserSession, tool: ToolListingEntity) {
        viewModelScope.launch {
            val result = repository.deleteTool(session, tool)
            result.onSuccess {
                _uiState.update { it.copy(toastMessage = "Removed '${tool.toolName}'.") }
                refreshMarketplace()
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.message ?: "Could not remove tool.") }
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(toastMessage = null, errorMessage = null) }
    }

    class Factory(
        private val repository: ToolListingRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ToolMarketViewModel(repository) as T
        }
    }
}
