package com.irremote.ar.core.ir

import android.content.Context
import android.hardware.ConsumerIrManager
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/** واجهة إرسال واحدة لكل التطبيق. */
interface IrTransmitter {
    fun isAvailable(): Boolean
    fun isCarrierSupported(frequencyHz: Int): Boolean
    suspend fun transmit(signal: IrSignalData): IrResult<Unit>
}

/** التنفيذ الفعلي عبر مُرسِل الأشعة تحت الحمراء المدمج في الهاتف. */
@Singleton
class ConsumerIrTransmitter @Inject constructor(
    @ApplicationContext private val context: Context,
) : IrTransmitter {

    private val manager: ConsumerIrManager? by lazy {
        context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
    }

    override fun isAvailable(): Boolean = try {
        manager?.hasIrEmitter() == true
    } catch (t: Throwable) {
        false
    }

    override fun isCarrierSupported(frequencyHz: Int): Boolean {
        val ir = manager ?: return false
        val ranges = try {
            ir.carrierFrequencies
        } catch (t: Throwable) {
            return true
        }
        if (ranges == null || ranges.isEmpty()) return true
        return ranges.any { frequencyHz in it.minFrequency..it.maxFrequency }
    }

    override suspend fun transmit(signal: IrSignalData): IrResult<Unit> = withContext(Dispatchers.IO) {
        val ir = manager ?: return@withContext IrResult.Failure(IrError.NoEmitter)
        if (!isAvailable()) return@withContext IrResult.Failure(IrError.NoEmitter)
        if (!isCarrierSupported(signal.frequencyHz)) {
            return@withContext IrResult.Failure(IrError.UnsupportedCarrier)
        }
        try {
            ir.transmit(signal.frequencyHz, signal.patternUs)
            IrResult.Success(Unit)
        } catch (e: IllegalArgumentException) {
            IrResult.Failure(IrError.UnsupportedCarrier)
        } catch (e: SecurityException) {
            IrResult.Failure(IrError.PermissionDenied)
        } catch (e: Exception) {
            IrResult.Failure(IrError.TransmitFailed(e.message ?: "خطأ غير معروف"))
        }
    }
}

/**
 * الواجهة الوحيدة للإرسال: ترمّز الكود ثم ترسله، وتعيد [IrResult] دائماً
 * برسالة عربية واضحة عند الفشل.
 */
@Singleton
class IrController @Inject constructor(
    private val transmitter: IrTransmitter,
    private val encoder: IrpEncoder,
) {
    fun isIrAvailable(): Boolean = transmitter.isAvailable()

    fun isCarrierSupported(frequencyHz: Int): Boolean = transmitter.isCarrierSupported(frequencyHz)

    suspend fun send(code: IrCode): IrResult<Unit> {
        return when (val encoded = encoder.encode(code)) {
            is IrResult.Success -> transmitter.transmit(encoded.value)
            is IrResult.Failure -> encoded
        }
    }

    fun encode(code: IrCode): IrResult<IrSignalData> = encoder.encode(code)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class IrModule {
    @Binds
    @Singleton
    abstract fun bindIrTransmitter(impl: ConsumerIrTransmitter): IrTransmitter
}
