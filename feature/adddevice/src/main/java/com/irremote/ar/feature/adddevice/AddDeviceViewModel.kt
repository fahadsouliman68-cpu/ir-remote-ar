package com.irremote.ar.feature.adddevice

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.irremote.ar.core.data.DeviceRepository
import com.irremote.ar.core.data.IrdbRepository
import com.irremote.ar.core.data.model.BrandAliases
import com.irremote.ar.core.data.model.DeviceType
import com.irremote.ar.core.ir.AcProtocol
import com.irremote.ar.core.ir.IrController
import com.irremote.ar.core.ir.IrResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AddDeviceUiState(
    val type: DeviceType = DeviceType.TV,
    val loading: Boolean = true,
    val brands: List<IrdbRepository.Brand> = emptyList(),
    val query: String = "",
    val selectedBrand: String? = null,
    val universal: IrdbRepository.CodeSet? = null,
    val models: List<IrdbRepository.CodeSet> = emptyList(),
    val scanning: Boolean = false,
    val scanTotal: Int = 0,
    val scanPosition: Int = 0,
    val scanItem: IrdbRepository.CodeSet? = null,
    val savedDeviceId: Long? = null,
    val message: String? = null,
    val isUnknownBrand: Boolean = false,
)

@HiltViewModel
class AddDeviceViewModel @Inject constructor(
    private val irdb: IrdbRepository,
    private val deviceRepository: DeviceRepository,
    private val irController: IrController,
) : ViewModel() {

    private val _state = MutableStateFlow(AddDeviceUiState())
    val state: StateFlow<AddDeviceUiState> = _state.asStateFlow()

    private var scanJob: Job? = null

    fun setType(type: DeviceType) {
        if (_state.value.type == type && !_state.value.loading) return
        scanJob?.cancel()
        _state.update {
            it.copy(
                type = type,
                loading = true,
                selectedBrand = null,
                universal = null,
                models = emptyList(),
                scanning = false,
                query = "",
                isUnknownBrand = false,
            )
        }
        viewModelScope.launch {
            runCatching { irdb.ensureLoaded() }
            _state.update { it.copy(loading = false, brands = irdb.brands(type)) }
        }
    }

    fun setQuery(query: String) {
        _state.update { it.copy(query = query) }
    }

    fun filteredBrands(): List<IrdbRepository.Brand> {
        val current = _state.value
        return current.brands
            .filter { BrandAliases.matches(it.name, current.query) }
            .sortedByDescending { it.codeSetCount }
    }

    fun selectBrand(brand: String) {
        val universal = irdb.universal(_state.value.type, brand)
        val models = irdb.models(_state.value.type, brand)
        _state.update {
            it.copy(
                selectedBrand = brand,
                universal = universal,
                models = models,
                isUnknownBrand = false,
            )
        }
    }

    /** «ماركة غير معروفة»: نبدأ البحث التلقائي عبر أكواد كل الماركات. */
    fun startUnknownBrandScan() {
        _state.update { it.copy(selectedBrand = null, universal = null, models = emptyList(), isUnknownBrand = true) }
        startScan()
    }

    fun backToBrands() {
        scanJob?.cancel()
        _state.update {
            it.copy(
                selectedBrand = null,
                universal = null,
                models = emptyList(),
                scanning = false,
                isUnknownBrand = false,
            )
        }
    }

    fun startScan() {
        scanJob?.cancel()
        val current = _state.value
        val candidates = irdb.candidates(current.type, current.selectedBrand, limit = 60)
        if (candidates.isEmpty()) {
            _state.update {
                it.copy(
                    scanning = false,
                    message = "لا توجد أكواد محفوظة لهذا النوع. جرّب استيراد أكواد من ملف محلي.",
                )
            }
            return
        }
        _state.update {
            it.copy(
                scanning = true,
                scanTotal = candidates.size,
                scanPosition = 1,
                scanItem = candidates.first(),
                message = null,
            )
        }
        scanJob = viewModelScope.launch {
            var index = 0
            while (isActive && index < candidates.size) {
                val candidate = candidates[index]
                _state.update {
                    it.copy(scanPosition = index + 1, scanItem = candidate)
                }
                candidate.powerIrCode()?.let { irController.send(it) }
                delay(SCAN_INTERVAL_MS)
                index++
            }
            if (isActive) {
                _state.update { it.copy(scanning = false) }
            }
        }
    }

    fun nextCandidate() {
        val current = _state.value
        val brand = current.selectedBrand
        val candidates = irdb.candidates(current.type, brand, limit = 60)
        if (candidates.isEmpty()) return
        val nextIndex = (current.scanPosition % candidates.size)
        _state.update {
            it.copy(
                scanning = false,
                scanItem = candidates[nextIndex],
                scanPosition = nextIndex + 1,
                scanTotal = candidates.size,
            )
        }
        candidates[nextIndex].powerIrCode()?.let { code ->
            viewModelScope.launch { irController.send(code) }
        }
    }

    fun stopScan() {
        scanJob?.cancel()
        _state.update { it.copy(scanning = false) }
    }

    fun testCode(codeSet: IrdbRepository.CodeSet) {
        val code = codeSet.powerIrCode()
        if (code == null) {
            _state.update { it.copy(message = "هذا الكود لا يحتوي على زر تشغيل") }
            return
        }
        viewModelScope.launch {
            val result = irController.send(code)
            if (result is IrResult.Failure) {
                _state.update { it.copy(message = result.error.message) }
            }
        }
    }

    fun saveCodeSet(codeSet: IrdbRepository.CodeSet) {
        scanJob?.cancel()
        viewModelScope.launch {
            val brand = if (_state.value.isUnknownBrand) "ماركة غير معروفة" else codeSet.brand
            val displayBrand = if (_state.value.isUnknownBrand) brand else BrandAliases.displayName(brand)
            val name = if (codeSet.isUniversal) {
                "$displayBrand — ${_state.value.type.label}"
            } else {
                "$displayBrand ${codeSet.model}"
            }
            val id = deviceRepository.addDevice(
                name = name.trim(),
                type = _state.value.type,
                brand = brand,
                model = codeSet.model,
                codesetId = codeSet.key,
            )
            _state.update { it.copy(scanning = false, savedDeviceId = id) }
        }
    }

    /** حفظ مكيّف يعمل ببروتوكول الحالة الكاملة (Gree / Coolix / Midea). */
    fun saveAcProtocol(protocol: AcProtocol) {
        viewModelScope.launch {
            val id = deviceRepository.addDevice(
                name = "${protocol.displayName} — مكيّف",
                type = DeviceType.AC,
                brand = protocol.displayName,
                model = "حالة كاملة",
                codesetId = "ac|stateful|${protocol.name}",
                acProtocol = protocol,
            )
            _state.update { it.copy(savedDeviceId = id) }
        }
    }

    fun importCsvFile(uri: Uri) {
        viewModelScope.launch {
            val result = irdb.importCsv(uri)
            val message = when {
                result.error != null -> result.error
                result.imported == 0 -> "لم يتم العثور على أكواد صالحة في الملف"
                else -> "تم استيراد ${result.imported} كوداً بنجاح"
            }
            _state.update {
                it.copy(
                    message = message,
                    brands = irdb.brands(it.type),
                )
            }
        }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }

    fun consumeSaved() {
        _state.update { it.copy(savedDeviceId = null) }
    }

    override fun onCleared() {
        scanJob?.cancel()
        super.onCleared()
    }

    companion object {
        private const val SCAN_INTERVAL_MS = 1500L
    }
}
