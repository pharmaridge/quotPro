// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.UserSession
import com.example.data.repository.DirectoryRatingRepository
import com.example.domain.model.DirectoryMarketProduct
import com.example.domain.model.DirectoryProvider
import com.example.domain.model.DirectoryRatingReview
import com.example.domain.model.MarketProductSortMode
import com.example.domain.model.MyExistingRating
import com.example.domain.model.RatingTargetType
import com.example.domain.model.ratingTargetKey
import com.example.domain.model.sortMarketProductsForPicker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ActiveRatingTarget(
    val targetType: RatingTargetType,
    val targetId: String,
    val targetTitle: String,
    val targetSubtitle: String = "",
    val avgRating: Double = 0.0,
    val ratingCount: Int = 0,
    val existingRating: MyExistingRating? = null
)

data class DirectoryUiState(
    val isLoadingProviders: Boolean = false,
    val isLoadingProducts: Boolean = false,
    val isLoadingReviews: Boolean = false,
    val isSubmittingRating: Boolean = false,
    val isProvidersLive: Boolean = false,
    val isProductsLive: Boolean = false,
    val providers: List<DirectoryProvider> = emptyList(),
    val products: List<DirectoryMarketProduct> = emptyList(),
    val searchQuery: String = "",
    val roleFilter: String = "ALL",
    val categoryFilter: String = "",
    val stateFilter: String = "",
    val lgaFilter: String = "",
    val marketFilter: String = "",
    val availableOnly: Boolean = false,
    val negotiableOnly: Boolean = false,
    val sortMode: MarketProductSortMode = MarketProductSortMode.BEST_VALUE,
    val userLatitude: Double? = null,
    val userLongitude: Double? = null,
    val sortProvidersByNearest: Boolean = false,
    val deviceId: String = "",
    val savedRaterName: String = "",
    val myRatingsByKey: Map<String, MyExistingRating> = emptyMap(),
    val activeRatingTarget: ActiveRatingTarget? = null,
    val activeTargetReviews: List<DirectoryRatingReview> = emptyList(),
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

class DirectoryViewModel(
    private val repository: DirectoryRatingRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DirectoryUiState())
    val uiState: StateFlow<DirectoryUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val deviceId = repository.getOrCreateDeviceId()
            val savedName = repository.getSavedRaterName()
            _uiState.update { it.copy(deviceId = deviceId, savedRaterName = savedName) }
        }
    }

    fun loadMyRatings(session: UserSession?) {
        viewModelScope.launch {
            val mine = repository.getMyRatingsMap(session)
            _uiState.update { it.copy(myRatingsByKey = mine) }
        }
    }

    fun loadProviders(
        roleFilter: String = _uiState.value.roleFilter,
        search: String = _uiState.value.searchQuery,
        category: String = _uiState.value.categoryFilter,
        state: String = _uiState.value.stateFilter,
        lga: String = _uiState.value.lgaFilter,
        marketOrPlaza: String = _uiState.value.marketFilter
    ) {
        _uiState.update {
            it.copy(
                isLoadingProviders = true,
                roleFilter = roleFilter,
                searchQuery = search,
                categoryFilter = category,
                stateFilter = state,
                lgaFilter = lga,
                marketFilter = marketOrPlaza,
                errorMessage = null
            )
        }
        viewModelScope.launch {
            val (items, isLive) = repository.fetchProviders(
                roleFilter = roleFilter,
                state = state.takeIf { it.isNotBlank() },
                lga = lga.takeIf { it.isNotBlank() },
                marketOrPlaza = marketOrPlaza.takeIf { it.isNotBlank() },
                category = category.takeIf { it.isNotBlank() },
                search = search.takeIf { it.isNotBlank() }
            )
            _uiState.update { st ->
                val sorted = com.example.domain.model.sortProvidersByTierAndDistance(
                    providers = items,
                    userLat = st.userLatitude,
                    userLng = st.userLongitude,
                    nearestFirst = st.sortProvidersByNearest
                )
                st.copy(
                    isLoadingProviders = false,
                    providers = sorted,
                    isProvidersLive = isLive
                )
            }
        }
    }

    fun loadProducts(
        search: String = _uiState.value.searchQuery,
        category: String = _uiState.value.categoryFilter,
        state: String = _uiState.value.stateFilter,
        lga: String = _uiState.value.lgaFilter,
        marketOrPlaza: String = _uiState.value.marketFilter,
        availableOnly: Boolean = _uiState.value.availableOnly,
        negotiableOnly: Boolean = _uiState.value.negotiableOnly,
        sortMode: MarketProductSortMode = _uiState.value.sortMode
    ) {
        _uiState.update {
            it.copy(
                isLoadingProducts = true,
                searchQuery = search,
                categoryFilter = category,
                stateFilter = state,
                lgaFilter = lga,
                marketFilter = marketOrPlaza,
                availableOnly = availableOnly,
                negotiableOnly = negotiableOnly,
                sortMode = sortMode,
                errorMessage = null
            )
        }
        viewModelScope.launch {
            val (items, isLive) = repository.fetchMarketProducts(
                state = state.takeIf { it.isNotBlank() },
                lga = lga.takeIf { it.isNotBlank() },
                marketOrPlaza = marketOrPlaza.takeIf { it.isNotBlank() },
                category = category.takeIf { it.isNotBlank() },
                availableOnly = availableOnly,
                negotiableOnly = negotiableOnly,
                search = search.takeIf { it.isNotBlank() },
                sortMode = sortMode
            )
            _uiState.update { st ->
                val resorted = sortMarketProductsForPicker(
                    products = items,
                    sortMode = st.sortMode,
                    userLat = st.userLatitude,
                    userLng = st.userLongitude
                )
                st.copy(
                    isLoadingProducts = false,
                    products = resorted,
                    isProductsLive = isLive
                )
            }
        }
    }

    fun setSortMode(mode: MarketProductSortMode) {
        _uiState.update { st ->
            val resorted = sortMarketProductsForPicker(
                products = st.products,
                sortMode = mode,
                userLat = st.userLatitude,
                userLng = st.userLongitude
            )
            st.copy(sortMode = mode, products = resorted)
        }
    }

    fun setUserCoordinates(latitude: Double?, longitude: Double?, autoEnableNearest: Boolean = true) {
        val valid = com.example.domain.model.isValidCoordinates(latitude, longitude)
        val lat = if (valid) latitude else null
        val lng = if (valid) longitude else null
        _uiState.update { st ->
            val nextNearest = if (valid && autoEnableNearest) true else if (!valid) false else st.sortProvidersByNearest
            val nextSortMode = when {
                valid && autoEnableNearest -> MarketProductSortMode.NEAREST
                !valid && st.sortMode == MarketProductSortMode.NEAREST -> MarketProductSortMode.BEST_VALUE
                else -> st.sortMode
            }
            st.copy(
                userLatitude = lat,
                userLongitude = lng,
                sortProvidersByNearest = nextNearest,
                sortMode = nextSortMode,
                providers = com.example.domain.model.sortProvidersByTierAndDistance(st.providers, lat, lng, nextNearest),
                products = sortMarketProductsForPicker(st.products, nextSortMode, lat, lng)
            )
        }
    }

    fun toggleSortProvidersByNearest(enabled: Boolean) {
        _uiState.update { st ->
            val active = enabled && com.example.domain.model.isValidCoordinates(st.userLatitude, st.userLongitude)
            st.copy(
                sortProvidersByNearest = active,
                providers = com.example.domain.model.sortProvidersByTierAndDistance(
                    st.providers,
                    st.userLatitude,
                    st.userLongitude,
                    active
                )
            )
        }
    }

    fun openRatingDialog(
        targetType: RatingTargetType,
        targetId: String,
        targetTitle: String,
        targetSubtitle: String = "",
        avgRating: Double = 0.0,
        ratingCount: Int = 0,
        session: UserSession? = null
    ) {
        val cachedExisting = _uiState.value.myRatingsByKey[ratingTargetKey(targetType, targetId)]
        _uiState.update {
            it.copy(
                activeRatingTarget = ActiveRatingTarget(
                    targetType = targetType,
                    targetId = targetId,
                    targetTitle = targetTitle,
                    targetSubtitle = targetSubtitle,
                    avgRating = avgRating,
                    ratingCount = ratingCount,
                    existingRating = cachedExisting
                ),
                activeTargetReviews = emptyList(),
                isLoadingReviews = true,
                errorMessage = null
            )
        }
        viewModelScope.launch {
            val deviceId = repository.getOrCreateDeviceId()
            val savedName = repository.getSavedRaterName()
            val existing = repository.fetchMyRatingForTarget(session, targetType, targetId)
            val reviews = repository.fetchRatingsForTarget(targetType, targetId)
            val liveAvg = reviews.firstOrNull()?.avgRating ?: avgRating
            val liveCount = reviews.firstOrNull()?.ratingCount ?: ratingCount
            val key = ratingTargetKey(targetType, targetId)
            _uiState.update { state ->
                val nextMap = state.myRatingsByKey.toMutableMap().apply {
                    if (existing != null) put(key, existing) else remove(key)
                }
                state.copy(
                    deviceId = deviceId,
                    savedRaterName = savedName.ifBlank { state.savedRaterName },
                    myRatingsByKey = nextMap,
                    isLoadingReviews = false,
                    activeTargetReviews = reviews,
                    activeRatingTarget = state.activeRatingTarget?.takeIf {
                        it.targetType == targetType && it.targetId == targetId
                    }?.copy(
                        avgRating = liveAvg,
                        ratingCount = liveCount,
                        existingRating = existing
                    )
                )
            }
        }
    }

    fun closeRatingDialog() {
        _uiState.update { it.copy(activeRatingTarget = null, activeTargetReviews = emptyList(), isLoadingReviews = false) }
    }

    fun submitRating(
        session: UserSession?,
        raterName: String,
        stars: Int,
        comment: String
    ) {
        val target = _uiState.value.activeRatingTarget ?: return
        _uiState.update { it.copy(isSubmittingRating = true, errorMessage = null) }
        viewModelScope.launch {
            val result = repository.submitRating(
                session = session,
                raterName = raterName,
                targetType = target.targetType,
                targetId = target.targetId,
                targetLabel = target.targetTitle,
                ratingStars = stars,
                comment = comment
            )
            result.onSuccess { saved ->
                val updatedReviews = repository.fetchRatingsForTarget(target.targetType, target.targetId)
                val mySaved = MyExistingRating(
                    ratingId = saved.ratingId,
                    targetType = saved.targetType,
                    targetId = saved.targetId,
                    raterName = saved.raterName,
                    raterRole = saved.raterRole,
                    rating = saved.rating,
                    comment = saved.comment,
                    updatedAtEpoch = saved.updatedAtEpoch,
                    isAccountLocked = false
                )
                val key = ratingTargetKey(saved.targetType, saved.targetId)
                _uiState.update { state ->
                    val updatedProviders = state.providers.map { p ->
                        if (p.ratingTargetType == saved.targetType && p.id == saved.targetId) {
                            p.copy(avgRating = saved.avgRating, ratingCount = saved.ratingCount)
                        } else p
                    }
                    val updatedProducts = sortMarketProductsForPicker(
                        state.products.map { prod ->
                            when {
                                saved.targetType == RatingTargetType.PRODUCT && prod.productUid == saved.targetId ->
                                    prod.copy(productAvgRating = saved.avgRating, productRatingCount = saved.ratingCount)
                                saved.targetType == RatingTargetType.SELLER && prod.sellerUserId == saved.targetId ->
                                    prod.copy(sellerAvgRating = saved.avgRating, sellerRatingCount = saved.ratingCount)
                                else -> prod
                            }
                        },
                        state.sortMode
                    )
                    state.copy(
                        isSubmittingRating = false,
                        savedRaterName = saved.raterName,
                        myRatingsByKey = state.myRatingsByKey + (key to mySaved),
                        providers = updatedProviders,
                        products = updatedProducts,
                        activeTargetReviews = updatedReviews,
                        activeRatingTarget = state.activeRatingTarget?.copy(
                            avgRating = saved.avgRating,
                            ratingCount = saved.ratingCount,
                            existingRating = mySaved
                        ),
                        statusMessage = saved.message
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSubmittingRating = false,
                        errorMessage = err.message ?: "Failed to save rating."
                    )
                }
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    class Factory(
        private val repository: DirectoryRatingRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DirectoryViewModel(repository) as T
        }
    }
}
