package com.irremote.ar.core.ir

import org.harctoolbox.ircore.IrSignal
import org.harctoolbox.irp.IrpDatabase
import org.harctoolbox.irp.NameUnassignedException
import org.harctoolbox.irp.Protocol
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/**
 * المحوّل المركزي: من كود IR (IRP / Pronto / NEC / حالة مكيّف) إلى إشارة جاهزة للإرسال.
 *
 * يعتمد على IrpTransmogrifier لتحويل أكواد IRP إلى إشارات، مع قاعدة البروتوكولات
 * المرفقة داخل التطبيق (irp-protocols.xml) حتى لا يحتاج أي اتصال بالإنترنت.
 */
@Singleton
class IrpEncoder @Inject constructor() {

    private val database: IrpDatabase by lazy { IrpDatabases.get() }

    fun encode(code: IrCode): IrResult<IrSignalData> {
        return try {
            when (code) {
                is IrCode.Irp -> encodeIrp(code.protocol, code.params)
                is IrCode.IrpString -> encodeProtocol(Protocol(code.irp), code.params)
                is IrCode.Pronto -> ProntoParser.parse(code.hex)
                is IrCode.NecHex -> encodeNec(code)
                is IrCode.Timings -> {
                    if (code.patternUs.isEmpty()) {
                        IrResult.Failure(IrError.InvalidCode("نمط المدد فارغ"))
                    } else {
                        IrResult.Success(IrSignalData(code.frequencyHz, code.patternUs))
                    }
                }
                is IrCode.Ac -> IrResult.Success(AcEncoder.encode(code.protocol, code.state))
            }
        } catch (t: Throwable) {
            IrResult.Failure(IrError.EncodeFailed(t.message ?: t.javaClass.simpleName))
        }
    }

    private fun encodeIrp(protocolName: String, params: Map<String, Long>): IrResult<IrSignalData> {
        val protocol = resolveProtocol(protocolName)
            ?: return IrResult.Failure(IrError.UnsupportedProtocol(protocolName))
        return encodeProtocol(protocol, params)
    }

    private fun resolveProtocol(rawName: String): Protocol? {
        val candidates = linkedSetOf(
            rawName.trim(),
            rawName.substringBefore('{').substringBefore('(').trim(),
        )
        for (candidate in candidates) {
            if (candidate.isEmpty()) continue
            try {
                return database.getProtocol(candidate)
            } catch (_: Exception) {
                // جرّب الاسم البديل في قاعدة البروتوكولات.
            }
            try {
                return database.getProtocolExpandAlias(candidate)
            } catch (_: Exception) {
                // لا يوجد، ننتقل للمرشح التالي.
            }
        }
        return null
    }

    private fun encodeProtocol(protocol: Protocol, params: Map<String, Long>): IrResult<IrSignalData> {
        // بعض البروتوكولات (مثل Samsung36 وSony20) تتطلب معاملات إضافية لا توجد
        // في ملفات irdb. نحاول إكمالها بالقيمة 0 بدل رفض الكود بالكامل.
        var currentParams = params
        var signal: IrSignal? = null
        var attempts = 0
        while (signal == null) {
            try {
                signal = protocol.toIrSignal(currentParams)
            } catch (e: NameUnassignedException) {
                val missing = MISSING_NAME.find(e.message.orEmpty())?.groupValues?.getOrNull(1)
                if (missing == null || attempts >= 4) {
                    return IrResult.Failure(IrError.EncodeFailed(e.message ?: "معامل ناقص"))
                }
                currentParams = currentParams + (missing to 0L)
                attempts++
            }
        }
        val resolved = signal ?: return IrResult.Failure(IrError.EncodeFailed("تعذّر توليد الإشارة"))
        val pattern = buildPattern(resolved)
        if (pattern.isEmpty()) {
            return IrResult.Failure(IrError.EncodeFailed("الإشارة الناتجة فارغة"))
        }
        if (pattern.size > MAX_PATTERN_LENGTH) {
            return IrResult.Failure(IrError.EncodeFailed("الإشارة طويلة جداً (${pattern.size} نبضة)"))
        }
        val frequency = (resolved.frequencyWithDefault ?: 38000.0).roundToInt()
        val dutyCycle = resolved.dutyCycle ?: 0.33
        return IrResult.Success(IrSignalData(frequency, pattern, dutyCycle))
    }

    /** إطار البداية + إطارا تكرار لضمان استقبال الأجهزة القديمة. */
    private fun buildPattern(signal: IrSignal): IntArray {
        val intro = positive(signal.introInts)
        val repeat = positive(signal.repeatInts)
        val ending = positive(signal.endingInts)
        if (repeat.isEmpty()) {
            return intro + ending
        }
        if (intro.isEmpty()) {
            return repeat + repeat + repeat + ending
        }
        return intro + repeat + repeat + ending
    }

    private fun positive(values: IntArray?): IntArray {
        if (values == null || values.isEmpty()) return IntArray(0)
        val filtered = values.filter { it > 0 }
        return if (filtered.size == values.size) values else filtered.toIntArray()
    }

    private fun encodeNec(code: IrCode.NecHex): IrResult<IrSignalData> {
        val params = mutableMapOf<String, Long>()
        val sub = code.subdevice
        if (sub != null) {
            params["D"] = (code.address and 0xFF).toLong()
            params["S"] = (sub and 0xFF).toLong()
        } else if (code.address > 0xFF) {
            params["D"] = ((code.address shr 8) and 0xFF).toLong()
            params["S"] = (code.address and 0xFF).toLong()
        } else {
            params["D"] = (code.address and 0xFF).toLong()
        }
        params["F"] = (code.command and 0xFF).toLong()
        return encodeIrp("NEC1", params)
    }

    companion object {
        private const val MAX_PATTERN_LENGTH = 900
        private val MISSING_NAME = Regex("Name\\s+\"?([A-Za-z_][A-Za-z0-9_]*)\"?\\s+not assigned")
    }
}

/** قاعدة البروتوكولات المرفقة مع التطبيق، تُحمَّل مرة واحدة فقط. */
internal object IrpDatabases {
    @Volatile
    private var instance: IrpDatabase? = null

    fun get(): IrpDatabase {
        instance?.let { return it }
        synchronized(this) {
            instance?.let { return it }
            val stream = IrpDatabases::class.java.classLoader
                ?.getResourceAsStream("irp-protocols.xml")
                ?: error("ملف بروتوكولات IR غير موجود داخل التطبيق")
            val database = stream.use { IrpDatabase(it) }
            instance = database
            return database
        }
    }
}
