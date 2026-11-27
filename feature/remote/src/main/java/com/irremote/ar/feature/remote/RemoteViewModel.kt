package com.irremote.ar.feature.remote

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.irremote.ar.core.data.CustomCodeParser
import com.irremote.ar.core.data.DeviceRepository
import com.irremote.ar.core.data.IrdbRepository
import com.irremote.ar.core.data.db.DeviceEntity
import com.irremote.ar.core.data.model.Buttons
import com.irremote.ar.core.data.model.DeviceType
import com.irremote.ar.core.ir.AcProtocol
import com.irremote.ar.core.ir.AcState
import com.irremote.ar.core.ir.IrCode
import com.irremote.ar.core.ir.IrController
import com.irremote.ar.core.ir.IrError
import com.irremote.ar.core.ir.IrResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RemoteUiState(
    val loading: Boolean = true,
    val device: DeviceEntity? = null,
    val deviceType: DeviceType = DeviceType.TV,
    val availableButtons: Set<String> = emptySet(),
    val customButtons: Set<String> = emptySet(),
    val acProtocol: AcProtocol? = null,
    val acState: AcState = AcState(),
    val message: String? = null,
    val transmitCount: Int = 0,
)

@HiltViewModel
class RemoteViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val deviceRepository: DeviceRepository,
    private val irdbRepository: IrdbRepository,
    private val irController: IrController,
) : ViewModel() {

    private val deviceId: Long = savedStateHandle.get<Long>("id") ?: 0L

    private val _state = MutableStateFlow(RemoteUiState())
    val state: StateFlow<RemoteUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            runCatching { irdbRepository.ensureLoaded() }
            deviceRepository.device(deviceId).collect { device ->
                if (device == null) {
                    _state.update { it.copy(loading = false, message = IrError.DeviceNotFound(deviceId).message) }
                    return@collect
                }
                val type = DeviceType.fromKey(device.type) ?: DeviceType.TV
                val codes = irdbRepository.codeSet(device.codesetId)?.codes?.keys.orEmpty()
                val custom = deviceRepository.customCodes(device.id).keys
                _state.update { current ->
                    current.copy(
                        loading = false,
                        device = device,
                        deviceType = type,
                        availableButtons = codes,
                        customButtons = custom,
                        acProtocol = device.acProtocol?.let { name ->
                            runCatching { AcProtocol.valueOf(name) }.getOrNull()
                        },
                        acState = current.acState.copy(
                            temperature = current.acState.temperature
                                .coerceIn(AcState.MIN_TEMP, AcState.MAX_TEMP),
                        ),
                    )
                }
            }
        }
    }

    fun press(buttonId: String) {
        val device = _state.value.device ?: return
        viewModelScope.launch {
            val code = deviceRepository.resolveCode(device, buttonId)
            if (code == null) {
                _state.update {
                    it.copy(
                        message = "لا يوجد كود محفوظ لهذا الزر. يمكنك استيراد كود مخصّص من القائمة.",
                    )
                }
                return@launch
            }
            send(code)
        }
    }

    fun toggleFavorite() {
        val device = _state.value.device ?: return
        viewModelScope.launch { deviceRepository.setFavorite(device.id, !device.favorite) }
    }

    // ------------------------------------------------------------- المكيّف

    fun toggleAcPower() {
        val newState = _state.value.acState.copy(power = !_state.value.acState.power)
        applyAcState(newState, fallbackButton = "power")
    }

    fun acTemperature(delta: Int) {
        val newState = _state.value.acState.withTemperature(delta)
        applyAcState(newState, fallbackButton = if (delta > 0) "temp_up" else "temp_down")
    }

    fun acNextMode() {
        applyAcState(_state.value.acState.nextMode(), fallbackButton = "mode")
    }

    fun acNextFan() {
        applyAcState(_state.value.acState.nextFan(), fallbackButton = "fan")
    }

    fun acSetMode(mode: com.irremote.ar.core.ir.AcMode) {
        applyAcState(_state.value.acState.copy(mode = mode), fallbackButton = "mode")
    }

    fun acSetFan(fan: com.irremote.ar.core.ir.AcFan) {
        applyAcState(_state.value.acState.copy(fan = fan), fallbackButton = "fan")
    }

    fun acToggleSwing() {
        applyAcState(
            _state.value.acState.copy(swing = !_state.value.acState.swing),
            fallbackButton = "swing",
        )
    }

    /**
     * إن كان المكيّف يعمل ببروتوكول حالة كاملة نرسل الحالة كاملة،
     * وإلا نرسل زر الريموت المقابل (temp_up, mode, swing ...).
     */
    private fun applyAcState(newState: AcState, fallbackButton: String) {
        _state.update { it.copy(acState = newState) }
        val protocol = _state.value.acProtocol
        if (protocol != null) {
            viewModelScope.launch { send(IrCode.Ac(protocol, newState)) }
        } else {
            press(fallbackButton)
        }
    }

    // ------------------------------------------------------- الأكواد المخصصة

    fun saveCustomCode(buttonId: String, format: String, text: String) {
        val device = _state.value.device ?: return
        val parsed = CustomCodeParser.parse(format, text)
        if (parsed is IrResult.Failure) {
            _state.update { it.copy(message = parsed.error.message) }
            return
        }
        viewModelScope.launch {
            deviceRepository.saveCustomCode(device.id, buttonId, format, text)
            val code = (parsed as IrResult.Success).value
            _state.update {
                it.copy(message = "تم حفظ الكود لزر «${Buttons.byId(buttonId)?.label ?: buttonId}»")
            }
            send(code)
        }
    }

    fun testCode(format: String, text: String) {
        val parsed = CustomCodeParser.parse(format, text)
        if (parsed is IrResult.Failure) {
            _state.update { it.copy(message = parsed.error.message) }
            return
        }
        viewModelScope.launch { send((parsed as IrResult.Success).value) }
    }

    private suspend fun send(code: IrCode) {
        when (val result = irController.send(code)) {
            is IrResult.Failure -> _state.update { it.copy(message = result.error.message) }
            is IrResult.Success -> _state.update { it.copy(transmitCount = it.transmitCount + 1) }
        }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }
}
