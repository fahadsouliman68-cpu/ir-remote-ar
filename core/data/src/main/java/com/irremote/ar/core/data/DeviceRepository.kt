package com.irremote.ar.core.data

import com.irremote.ar.core.data.db.CustomCodeEntity
import com.irremote.ar.core.data.db.CustomCodeDao
import com.irremote.ar.core.data.db.DeviceDao
import com.irremote.ar.core.data.db.DeviceEntity
import com.irremote.ar.core.data.model.DeviceType
import com.irremote.ar.core.ir.AcProtocol
import com.irremote.ar.core.ir.IrCode
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DeviceRepository @Inject constructor(
    private val deviceDao: DeviceDao,
    private val customCodeDao: CustomCodeDao,
    private val irdb: IrdbRepository,
) {

    fun devices(): Flow<List<DeviceEntity>> = deviceDao.observeAll()

    fun device(id: Long): Flow<DeviceEntity?> = deviceDao.observeById(id)

    suspend fun addDevice(
        name: String,
        type: DeviceType,
        brand: String,
        model: String,
        codesetId: String,
        acProtocol: AcProtocol? = null,
    ): Long {
        val sortOrder = (deviceDao.maxSortOrder() ?: 0) + 1
        return deviceDao.insert(
            DeviceEntity(
                name = name,
                type = type.key,
                brand = brand,
                model = model,
                codesetId = codesetId,
                acProtocol = acProtocol?.name,
                sortOrder = sortOrder,
            )
        )
    }

    suspend fun rename(id: Long, name: String) {
        val device = deviceDao.findById(id) ?: return
        deviceDao.update(device.copy(name = name.trim().ifEmpty { device.name }))
    }

    suspend fun setFavorite(id: Long, favorite: Boolean) {
        val device = deviceDao.findById(id) ?: return
        deviceDao.update(device.copy(favorite = favorite))
    }

    suspend fun delete(id: Long) {
        customCodeDao.deleteForDevice(id)
        deviceDao.deleteById(id)
    }

    /** إعادة الترتيب: تحريك الجهاز خطوة للأعلى أو الأسفل. */
    suspend fun move(id: Long, up: Boolean) {
        val all = deviceDao.all().sortedWith(compareBy<DeviceEntity> { it.sortOrder }.thenBy { it.id })
        val index = all.indexOfFirst { it.id == id }
        if (index < 0) return
        val swapWith = if (up) index - 1 else index + 1
        if (swapWith !in all.indices) return
        val reordered = all.toMutableList()
        val item = reordered.removeAt(index)
        reordered.add(swapWith, item)
        reordered.forEachIndexed { order, device ->
            if (device.sortOrder != order) deviceDao.update(device.copy(sortOrder = order))
        }
    }

    suspend fun saveCustomCode(deviceId: Long, button: String, format: String, code: String) {
        customCodeDao.upsert(CustomCodeEntity(deviceId, button, format, code))
    }

    suspend fun customCodes(deviceId: Long): Map<String, String> =
        customCodeDao.forDevice(deviceId).associate { it.button to "${it.format}|${it.code}" }

    /**
     * يحدد الكود الذي سيُرسل لزر معيّن: الكود المخصّص أولاً،
     * ثم كود قاعدة irdb للجهاز.
     */
    suspend fun resolveCode(device: DeviceEntity, button: String): IrCode? {
        val custom = customCodeDao.find(device.id, button)
        if (custom != null) {
            return CustomCodeParser.parse(custom.format, custom.code).getOrNull()
        }
        return irdb.codeSet(device.codesetId)?.irCode(button)
    }

    fun codesetFor(device: DeviceEntity): IrdbRepository.CodeSet? = irdb.codeSet(device.codesetId)
}
