package com.goflowstudio.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.goflowstudio.core.data.AppearanceRepository
import com.goflowstudio.core.data.EnvironmentCheck
import com.goflowstudio.core.data.StorageRepository
import com.goflowstudio.core.data.SystemStatusRepository
import com.goflowstudio.core.model.AppearanceSettings
import com.goflowstudio.core.model.ComponentStatus
import com.goflowstudio.core.model.GlassBlurMode
import com.goflowstudio.core.model.MotionPreference
import com.goflowstudio.core.model.StatusRules
import com.goflowstudio.core.model.StorageUsage
import com.goflowstudio.core.model.formatBytes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface StorageState {
    data object Loading : StorageState
    data class Loaded(val usage: StorageUsage) : StorageState
    data class Failed(val reason: String) : StorageState
}

data class SettingsUiState(
    val appearance: AppearanceSettings = AppearanceSettings(),
    val storage: StorageState = StorageState.Loading,
    val clearingCache: Boolean = false,
    /** Result of the last cache clear, for example "Freed 1.2 MB". */
    val cacheMessage: String? = null,
    /** Real-time statuses, null while the first check runs. */
    val components: List<ComponentStatus>? = null,
)

class SettingsViewModel(
    private val appearance: AppearanceRepository,
    private val storage: StorageRepository,
    systemStatus: SystemStatusRepository,
) : ViewModel() {

    private val storageState = MutableStateFlow<StorageState>(StorageState.Loading)
    private val clearing = MutableStateFlow(false)
    private val cacheMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        appearance.settings,
        storageState,
        clearing,
        cacheMessage,
        systemStatus.check,
    ) { appearance, storage, clearing, message, check ->
        SettingsUiState(
            appearance = appearance,
            storage = storage,
            clearingCache = clearing,
            cacheMessage = message,
            components = (check as? EnvironmentCheck.Done)?.let { StatusRules.productionStatus(it.snapshot) },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    init {
        loadStorage()
    }

    fun loadStorage() {
        viewModelScope.launch {
            storageState.value = StorageState.Loading
            storageState.value = runCatching { storage.usage() }.fold(
                onSuccess = { StorageState.Loaded(it) },
                onFailure = { StorageState.Failed(it.message ?: it.javaClass.simpleName) },
            )
        }
    }

    fun setBlurMode(mode: GlassBlurMode) {
        viewModelScope.launch { appearance.setBlurMode(mode) }
    }

    fun setMotion(preference: MotionPreference) {
        viewModelScope.launch { appearance.setMotion(preference) }
    }

    fun clearCache() {
        if (clearing.value) return
        viewModelScope.launch {
            clearing.value = true
            cacheMessage.value = runCatching { storage.clearCache() }.fold(
                onSuccess = { freed -> if (freed > 0) "Freed ${formatBytes(freed)}" else "The cache was already empty" },
                onFailure = { "Couldn't clear the cache: ${it.message ?: it.javaClass.simpleName}" },
            )
            clearing.value = false
            loadStorage()
        }
    }

    companion object {
        fun factory(
            appearance: AppearanceRepository,
            storage: StorageRepository,
            systemStatus: SystemStatusRepository,
        ): ViewModelProvider.Factory = viewModelFactory { initializer { SettingsViewModel(appearance, storage, systemStatus) } }
    }
}
