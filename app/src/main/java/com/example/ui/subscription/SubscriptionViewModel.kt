package com.example.ui.subscription

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.ActivationCodeRecord
import com.example.data.model.SubscriptionSnapshotState
import com.example.data.model.UserSubscription
import com.example.data.repository.SubscriptionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface RedemptionUiState {
    data object Idle : RedemptionUiState
    data object Loading : RedemptionUiState
    data class Success(val subscription: UserSubscription) : RedemptionUiState
    data class Error(val message: String) : RedemptionUiState
}

class SubscriptionViewModel(
    private val userId: String,
    private val repository: SubscriptionRepository
) : ViewModel() {

    val subscriptionState: StateFlow<SubscriptionSnapshotState> = repository
        .observeSubscription(userId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SubscriptionSnapshotState(
                isLoading = userId != "guest_local",
                isGuest = userId == "guest_local"
            )
        )

    private val _redemptionState = MutableStateFlow<RedemptionUiState>(RedemptionUiState.Idle)
    val redemptionState: StateFlow<RedemptionUiState> = _redemptionState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _adminActionMessage = MutableStateFlow<String?>(null)
    val adminActionMessage: StateFlow<String?> = _adminActionMessage.asStateFlow()

    val adminIssuedCodes: StateFlow<List<ActivationCodeRecord>> = repository
        .observeAdminIssuedCodes()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val isAdmin: Boolean
        get() = repository.isCurrentUserAdmin()

    val verifiedEmail: String
        get() = repository.currentVerifiedEmail().orEmpty()

    val isEmailVerified: Boolean
        get() = repository.isCurrentUserVerifiedGoogle()

    init {
        if (userId != "guest_local" && userId.isNotBlank()) {
            viewModelScope.launch {
                repository.ensureTrialInitializedIfNew()
            }
        }
    }

    fun refreshFromServer() {
        if (userId == "guest_local" || _isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            repository.refreshFromServer()
            _isRefreshing.value = false
        }
    }

    fun redeemActivationCode(rawCode: String) {
        if (_redemptionState.value is RedemptionUiState.Loading) return
        viewModelScope.launch {
            _redemptionState.value = RedemptionUiState.Loading
            val result = repository.redeemActivationCode(rawCode)
            _redemptionState.value = result.fold(
                onSuccess = { RedemptionUiState.Success(it) },
                onFailure = { err ->
                    RedemptionUiState.Error(err.message ?: "Failed to verify activation code.")
                }
            )
        }
    }

    fun resetRedemptionFeedback() {
        _redemptionState.value = RedemptionUiState.Idle
    }

    fun issueCodeForGmail(targetGmail: String) {
        viewModelScope.launch {
            _adminActionMessage.value = null
            val result = repository.issueActivationCodeForEmail(targetGmail)
            _adminActionMessage.value = result.fold(
                onSuccess = { rec -> "Issued code ${rec.code} for ${rec.allowedEmail}" },
                onFailure = { err -> "Failed: ${err.message}" }
            )
        }
    }

    fun clearAdminMessage() {
        _adminActionMessage.value = null
    }

    class Factory(
        private val context: Context,
        private val userId: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SubscriptionViewModel(
                userId = userId,
                repository = SubscriptionRepository(context.applicationContext)
            ) as T
        }
    }
}
