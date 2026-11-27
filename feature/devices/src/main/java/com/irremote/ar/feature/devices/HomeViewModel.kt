package com.irremote.ar.feature.devices

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.irremote.ar.core.data.DeviceRepository
import com.irremote.ar.core.data.SettingsRepository
import com.irremote.ar.core.data.db.DeviceEntity
import com.irremote.ar.core.data.model.DeviceType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeSection(val type: DeviceType, val devices: List<DeviceEntity>)

data class HomeUiState(
    val loading: Boolean = true,
    val sections: List<HomeSection> = emptyList(),
    val favorites: List<DeviceEntity> = emptyList(),
    val totalDevices: Int = 0,
    val hapticsEnabled: Boolean = true,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val deviceRepository: DeviceRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    val state: StateFlow<HomeUiState> = combine(
        deviceRepository.devices(),
        settingsRepository.hapticsEnabled,
    ) { devices, haptics ->
        val sections = DeviceType.entries.mapNotNull { type ->
            val inType = devices.filter { it.type == type.key }
            if (inType.isEmpty()) null else HomeSection(type, inType)
        }
        HomeUiState(
            loading = false,
            sections = sections,
            favorites = devices.filter { it.favorite },
            totalDevices = devices.size,
            hapticsEnabled = haptics,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun toggleFavorite(id: Long, favorite: Boolean) {
        viewModelScope.launch { deviceRepository.setFavorite(id, favorite) }
    }

    fun rename(id: Long, name: String) {
        viewModelScope.launch { deviceRepository.rename(id, name) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { deviceRepository.delete(id) }
    }

    fun move(id: Long, up: Boolean) {
        viewModelScope.launch { deviceRepository.move(id, up) }
    }

    fun setHaptics(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHapticsEnabled(enabled) }
    }
}
