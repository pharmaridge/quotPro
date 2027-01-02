// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AdvertSubscriptionEntity
import com.example.data.local.UserSession
import com.example.data.repository.AdvertDraft
import com.example.data.repository.AdvertRepository
import com.example.data.repository.isAdvertActiveNow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AdvertViewModel(
    private val repository: AdvertRepository
) : ViewModel() {

    val allAdverts: StateFlow<List<AdvertSubscriptionEntity>> = repository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val activeAdverts: StateFlow<List<AdvertSubscriptionEntity>> = repository.observeAllActive()
        .map { list ->
            val now = System.currentTimeMillis()
            list.filter { isAdvertActiveNow(it, "ALL", now) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun refreshPublicAdverts(placement: String? = null) {
        viewModelScope.launch {
            repository.refreshPublicAdverts(placement)
        }
    }

    fun adminLoadAdverts(session: UserSession) {
        viewModelScope.launch {
            _busy.value = true
            repository.adminListAdverts(session)
                .onFailure { _message.value = it.message ?: "Could not load adverts." }
            _busy.value = false
        }
    }

    fun adminSaveAdvert(
        session: UserSession,
        draft: AdvertDraft,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            repository.adminUpsertAdvert(session, draft)
                .onSuccess {
                    _message.value = "Advert subscription saved."
                    onSaved()
                }
                .onFailure { _message.value = it.message ?: "Unable to save advert subscription." }
            _busy.value = false
        }
    }

    fun adminDeleteAdvert(session: UserSession, advertId: String) {
        viewModelScope.launch {
            _busy.value = true
            repository.adminDeleteAdvert(session, advertId)
                .onSuccess { _message.value = "Advert deleted." }
                .onFailure { _message.value = it.message ?: "Unable to delete advert." }
            _busy.value = false
        }
    }

    fun clearMessage() {
        _message.value = null
    }

    class Factory(private val repository: AdvertRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AdvertViewModel(repository) as T
        }
    }
}
