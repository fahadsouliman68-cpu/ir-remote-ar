package com.irremote.ar.core.ir

import kotlin.math.roundToInt

/**
 * محلّل أكواد Pronto (الصيغة 0000 المتعلمة و0100 الخام).
 * مثال: `0000 006D 0022 0002 0157 00AC ...`
 */
object ProntoParser {

    fun parse(hex: String): IrResult<IrSignalData> {
        val words = try {
            hex.trim()
                .split(Regex("[\\s,;]+"))
                .filter { it.isNotBlank() }
                .map { it.removePrefix("0x").removePrefix("0X").toInt(16) }
        } catch (e: NumberFormatException) {
            return IrResult.Failure(IrError.InvalidCode("Pronto يحتوي على رموز غير سداسية عشرية"))
        }
        if (words.size < 6) {
            return IrResult.Failure(IrError.InvalidCode("كود Pronto قصير جداً"))
        }
        val frequencyWord = words[1]
        if (frequencyWord == 0) {
            return IrResult.Failure(IrError.InvalidCode("تردد Pronto غير صالح"))
        }
        val frequencyHz = (1_000_000.0 / (frequencyWord * 0.241246)).roundToInt()
        if (frequencyHz !in 15_000..60_000) {
            return IrResult.Failure(IrError.InvalidCode("تردد Pronto خارج النطاق المدعوم ($frequencyHz هرتز)"))
        }
        // كل وحدة Pronto تساوي هذه المدة بالميكروثانية.
        val unitUs = frequencyWord * 0.241246

        val isRawFormat = words[0] == 0x0100
        val values = if (isRawFormat) words.drop(4) else words.drop(4)
        if (values.size < 2) {
            return IrResult.Failure(IrError.InvalidCode("لا توجد نبضات في كود Pronto"))
        }

        val durations = ArrayList<Int>(values.size)
        for (value in values) {
            val duration = (value * unitUs).roundToInt()
            if (duration <= 0) break
            durations.add(duration)
        }
        if (durations.size < 2) {
            return IrResult.Failure(IrError.InvalidCode("لا توجد نبضات صالحة في كود Pronto"))
        }
        if (durations.size % 2 != 0) durations.removeAt(durations.size - 1)
        return IrResult.Success(IrSignalData(frequencyHz, durations.toIntArray()))
    }
}
