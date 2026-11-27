package com.irremote.ar.core.ir

/** بروتوكولات المكيّفات ذات الحالة الكاملة المدعومة في المُرمِّز. */
enum class AcProtocol(val displayName: String, val note: String = "") {
    Gree("Gree / AUX / Chigo", "بروتوكول صيني شائع جداً"),
    Coolix("Coolix / Midea القديم", "مكيّفات Midea وToshiba القديمة"),
    Midea("Midea 48-bit", "أغلب مكيّفات Midea الحديثة"),
}

enum class AcMode(val label: String) {
    Auto("تلقائي"),
    Cool("تبريد"),
    Heat("تدفئة"),
    Fan("مروحة"),
    Dry("تجفيف"),
}

enum class AcFan(val label: String) {
    Auto("تلقائي"),
    Low("منخفض"),
    Medium("متوسط"),
    High("عالي"),
}

/** الحالة الكاملة للمكيّف كما ستُرسل في إشارة واحدة. */
data class AcState(
    val power: Boolean = true,
    val mode: AcMode = AcMode.Cool,
    val temperature: Int = 24,
    val fan: AcFan = AcFan.Auto,
    val swing: Boolean = false,
) {
    fun withTemperature(delta: Int): AcState =
        copy(temperature = (temperature + delta).coerceIn(MIN_TEMP, MAX_TEMP))

    fun nextMode(): AcState {
        val modes = AcMode.entries
        return copy(mode = modes[(modes.indexOf(mode) + 1) % modes.size])
    }

    fun nextFan(): AcState {
        val fans = AcFan.entries
        return copy(fan = fans[(fans.indexOf(fan) + 1) % fans.size])
    }

    companion object {
        const val MIN_TEMP = 16
        const val MAX_TEMP = 30
    }
}
