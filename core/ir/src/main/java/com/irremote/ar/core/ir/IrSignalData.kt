package com.irremote.ar.core.ir

/**
 * إشارة أشعة تحت حمراء جاهزة للإرسال.
 *
 * @param frequencyHz تردد الحامل (عادة 36000-40000 هرتز).
 * @param patternUs نمط المدد بالميكروثانية: تبدأ بفترة تشغيل ثم إطفاء بالتبادل.
 */
data class IrSignalData(
    val frequencyHz: Int,
    val patternUs: IntArray,
    val dutyCycle: Double = 0.33,
) {
    val totalDurationUs: Long
        get() = patternUs.fold(0L) { acc, value -> acc + value }

    val frameCount: Int
        get() = patternUs.size

    fun contentEquals(other: IrSignalData): Boolean =
        frequencyHz == other.frequencyHz && patternUs.contentEquals(other.patternUs)

    override fun toString(): String =
        "IrSignalData(frequencyHz=$frequencyHz, frames=${patternUs.size}, durationUs=$totalDurationUs)"
}
