package com.irremote.ar.core.ir

/**
 * مُرمِّز المكيّفات ذات الحالة الكاملة.
 *
 * على خلاف أجهزة التلفاز التي ترسل «زراً» واحداً لكل ضغطة، ترسل ريموتات المكيّفات
 * الحالة كاملة (تشغيل، وضع، حرارة، سرعة، تأرجح) في إشارة واحدة. لذلك تُبنى البايتات
 * هنا مباشرة ثم تُحوَّل إلى مدد زمنية.
 *
 * الأنماط الزمنية والترددات مأخوذة من توثيق بروتوكولات Gree وCoolix وMidea
 * (38 كيلوهرتز، تعديل عرض النبضة).
 */
object AcEncoder {

    fun encode(protocol: AcProtocol, state: AcState): IrSignalData = when (protocol) {
        AcProtocol.Gree -> gree(state)
        AcProtocol.Coolix -> coolix(state)
        AcProtocol.Midea -> midea(state)
    }

    // ---------------------------------------------------------------- Gree

    private const val GREE_HDR_MARK = 9000
    private const val GREE_HDR_SPACE = 4500
    private const val GREE_BIT_MARK = 620
    private const val GREE_ONE_SPACE = 1600
    private const val GREE_ZERO_SPACE = 540
    private const val GREE_GAP = 19980

    private fun gree(state: AcState): IrSignalData {
        val bytes = IntArray(8)
        val modeCode = when (state.mode) {
            AcMode.Auto -> 0
            AcMode.Cool -> 1
            AcMode.Dry -> 2
            AcMode.Fan -> 3
            AcMode.Heat -> 4
        }
        val fanCode = when (state.fan) {
            AcFan.Auto -> 0
            AcFan.Low -> 1
            AcFan.Medium -> 2
            AcFan.High -> 3
        }
        bytes[0] = modeCode or
            (if (state.power) 0x08 else 0) or
            (fanCode shl 4) or
            (if (state.swing) 0x40 else 0)
        bytes[1] = (state.temperature - AcState.MIN_TEMP) and 0x0F
        bytes[2] = 0x00
        bytes[3] = 0x50 // بتات ثابتة في ريموتات Gree
        bytes[4] = if (state.swing) 0x01 else 0x00 // تأرجح رأسي تلقائي
        bytes[5] = 0x20 // بتات ثابتة
        bytes[6] = 0x00
        // مجموع التحقق: نصف بايت علوي من البايت الأخير (خوارزمية Kelvinator/Gree)
        var sum = 10
        for (i in 0..3) sum += bytes[i] and 0x0F
        for (i in 4..6) sum += (bytes[i] shr 4) and 0x0F
        bytes[7] = (sum and 0x0F) shl 4

        val pattern = IntListBuilder(80)
        pattern.add(GREE_HDR_MARK, GREE_HDR_SPACE)
        for (b in bytes) {
            for (bit in 0 until 8) {
                pattern.add(GREE_BIT_MARK)
                pattern.add(if ((b shr bit) and 1 == 1) GREE_ONE_SPACE else GREE_ZERO_SPACE)
            }
        }
        pattern.add(GREE_BIT_MARK, GREE_GAP)
        return IrSignalData(38000, pattern.build())
    }

    // -------------------------------------------------------------- Coolix

    private const val COOLIX_HDR_MARK = 4692
    private const val COOLIX_HDR_SPACE = 4416
    private const val COOLIX_BIT_MARK = 552
    private const val COOLIX_ONE_SPACE = 1656
    private const val COOLIX_ZERO_SPACE = 552
    private const val COOLIX_MIN_GAP = 5244

    /** جدول الحرارة في Coolix ليس خطياً: 17°..30°. */
    private val COOLIX_TEMP_MAP = intArrayOf(
        0b0000, 0b0001, 0b0011, 0b0010, 0b0110, 0b0111, 0b0101,
        0b0100, 0b1100, 0b1101, 0b1001, 0b1000, 0b1010, 0b1011,
    )

    private const val COOLIX_POWER_OFF = 0xB27BE0

    private fun coolix(state: AcState): IrSignalData {
        val raw = if (!state.power) {
            COOLIX_POWER_OFF
        } else {
            var value = 0
            value = value or (0xB shl 20) // بتات ثابتة
            val tempIndex = (state.temperature - 17).coerceIn(0, COOLIX_TEMP_MAP.size - 1)
            value = value or (COOLIX_TEMP_MAP[tempIndex] shl 4)
            val modeCode = when (state.mode) {
                AcMode.Cool -> 0b000
                AcMode.Dry -> 0b001
                AcMode.Auto -> 0b010
                AcMode.Heat -> 0b011
                AcMode.Fan -> 0b100
            }
            value = value or (modeCode shl 2)
            val fanCode = when (state.fan) {
                AcFan.Low -> 0b100
                AcFan.Medium -> 0b010
                AcFan.High -> 0b001
                AcFan.Auto -> 0b101
            }
            value = value or (fanCode shl 13)
            value
        }

        val pattern = IntListBuilder(140)
        repeat(2) {
            pattern.add(COOLIX_HDR_MARK, COOLIX_HDR_SPACE)
            for (byteIndex in 2 downTo 0) {
                val segment = (raw shr (byteIndex * 8)) and 0xFF
                appendCoolixByte(pattern, segment)
                appendCoolixByte(pattern, segment xor 0xFF)
            }
            pattern.add(COOLIX_BIT_MARK, COOLIX_MIN_GAP)
        }
        return IrSignalData(38000, pattern.build())
    }

    private fun appendCoolixByte(pattern: IntListBuilder, value: Int) {
        for (bit in 7 downTo 0) {
            pattern.add(COOLIX_BIT_MARK)
            pattern.add(if ((value shr bit) and 1 == 1) COOLIX_ONE_SPACE else COOLIX_ZERO_SPACE)
        }
    }

    // --------------------------------------------------------------- Midea

    private const val MIDEA_HDR_MARK = 4480
    private const val MIDEA_HDR_SPACE = 4480
    private const val MIDEA_BIT_MARK = 560
    private const val MIDEA_ONE_SPACE = 1680
    private const val MIDEA_ZERO_SPACE = 560
    private const val MIDEA_GAP = 5600

    private fun midea(state: AcState): IrSignalData {
        val bytes = IntArray(6)
        bytes[1] = 0xFF // حساس الحرارة معطّل
        bytes[2] = 0x7F // مؤقت الإيقاف غير مستخدم
        bytes[3] = (state.temperature - 17) and 0x1F
        val modeCode = when (state.mode) {
            AcMode.Auto -> 0b000
            AcMode.Cool -> 0b001
            AcMode.Dry -> 0b010
            AcMode.Heat -> 0b011
            AcMode.Fan -> 0b100
        }
        val fanCode = when (state.fan) {
            AcFan.Auto -> 0b00
            AcFan.Low -> 0b01
            AcFan.Medium -> 0b10
            AcFan.High -> 0b11
        }
        bytes[4] = modeCode or (fanCode shl 3) or (if (state.power) 0x80 else 0)
        bytes[5] = 0xA0 // نوع الرسالة العادي + ترويسة ثابتة
        bytes[0] = mideaChecksum(bytes)

        val pattern = IntListBuilder(60)
        pattern.add(MIDEA_HDR_MARK, MIDEA_HDR_SPACE)
        for (b in bytes) {
            for (bit in 0 until 8) {
                pattern.add(MIDEA_BIT_MARK)
                pattern.add(if ((b shr bit) and 1 == 1) MIDEA_ONE_SPACE else MIDEA_ZERO_SPACE)
            }
        }
        pattern.add(MIDEA_BIT_MARK, MIDEA_GAP)
        return IrSignalData(38000, pattern.build())
    }

    private fun mideaChecksum(bytes: IntArray): Int {
        var sum = 0
        for (i in 1..5) sum += reverseBits(bytes[i] and 0xFF, 8)
        return reverseBits((256 - (sum and 0xFF)) and 0xFF, 8)
    }

    private fun reverseBits(value: Int, bits: Int): Int {
        var input = value
        var result = 0
        repeat(bits) {
            result = (result shl 1) or (input and 1)
            input = input shr 1
        }
        return result
    }

    /** مساعد لتجميع المدد بسرعة دون إنشاء قوائم وسيطة. */
    private class IntListBuilder(capacity: Int) {
        private var data = IntArray(capacity)
        private var size = 0

        fun add(vararg values: Int) {
            if (size + values.size > data.size) {
                data = data.copyOf(maxOf(data.size * 2, size + values.size))
            }
            for (value in values) data[size++] = value
        }

        fun build(): IntArray = data.copyOf(size)
    }
}
