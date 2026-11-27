package com.irremote.ar.core.ir

/** كود IR بصيغه المختلفة. كل الصيغ تُحوَّل إلى إشارة عبر [IrpEncoder]. */
sealed interface IrCode {

    /** كود IRP معرّف بالاسم (NEC1, RC5, Sony12 ...) مع معاملاته. */
    data class Irp(val protocol: String, val params: Map<String, Long> = emptyMap()) : IrCode

    /** كود IRP مكتوب نصاً كاملاً، مثل {38.0k,564,msb}... */
    data class IrpString(val irp: String, val params: Map<String, Long> = emptyMap()) : IrCode

    /** كود Pronto (تعلمته من ريموت آخر)، مثل 0000 006D 0022 0002 ... */
    data class Pronto(val hex: String) : IrCode

    /** كود NEC خام: عنوان + أمر، ويمكن تحديد العنوان الفرعي. */
    data class NecHex(val address: Int, val command: Int, val subdevice: Int? = null) : IrCode

    /** مدد جاهزة بالميكروثانية (أكواد مستوردة خام). */
    data class Timings(val frequencyHz: Int, val patternUs: IntArray) : IrCode

    /** حالة مكيّف كاملة تُرمَّز عبر [AcEncoder]. */
    data class Ac(val protocol: AcProtocol, val state: AcState) : IrCode

    companion object {
        /**
         * صف من قاعدة irdb: protocol + device + subdevice + function.
         * القيمة -1 تعني «غير محدد».
         */
        fun fromIrdb(protocol: String, device: Int, subdevice: Int, function: Int): IrCode {
            val params = mutableMapOf<String, Long>()
            if (device >= 0) params["D"] = device.toLong()
            if (subdevice >= 0) params["S"] = subdevice.toLong()
            if (function >= 0) params["F"] = function.toLong()
            return Irp(protocol.trim(), params)
        }
    }
}
