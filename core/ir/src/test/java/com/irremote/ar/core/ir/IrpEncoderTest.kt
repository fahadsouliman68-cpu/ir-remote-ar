package com.irremote.ar.core.ir

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.JUnit4

@RunWith(JUnit4::class)
class IrpEncoderTest {

    private val encoder = IrpEncoder()

    private fun encodeOk(code: IrCode): IrSignalData {
        val result = encoder.encode(code)
        assertTrue(
            "التوقع نجاح الترميز لكن كانت النتيجة: ${(result as? IrResult.Failure)?.error?.message}",
            result is IrResult.Success,
        )
        return (result as IrResult.Success).value
    }

    @Test
    fun `NEC1 ينتج إشارة 38 كيلوهرتز بإطار كامل`() {
        val signal = encodeOk(IrCode.Irp("NEC1", mapOf("D" to 1L, "S" to 1L, "F" to 2L)))
        assertTrue("التردد يجب أن يكون قريباً من 38 كيلوهرتز", signal.frequencyHz in 36_000..40_000)
        assertTrue("عدد النبضات صغير جداً", signal.patternUs.size >= 66)
        assertTrue("ترويسة NEC غير صحيحة", signal.patternUs[0] in 8_500..9_500)
        assertTrue("فاصل الترويسة غير صحيح", signal.patternUs[1] in 4_000..5_000)
        assertEquals(0, signal.patternUs.size % 2)
    }

    @Test
    fun `كل البروتوكولات المطلوبة تُرمَّز بنجاح`() {
        val cases = mapOf(
            "NEC1" to mapOf("D" to 1L, "S" to 1L, "F" to 2L),
            "NECx1" to mapOf("D" to 1L, "S" to 1L, "F" to 2L),
            "RC5" to mapOf("D" to 1L, "F" to 2L),
            "RC6" to mapOf("D" to 1L, "F" to 2L),
            "Sony12" to mapOf("D" to 1L, "F" to 21L),
            "Sony20" to mapOf("D" to 1L, "F" to 21L),
            "Samsung36" to mapOf("D" to 7L, "S" to 7L, "F" to 2L),
            "Panasonic" to mapOf("D" to 1L, "S" to 1L, "F" to 2L),
            "JVC" to mapOf("D" to 1L, "F" to 2L),
            "Sharp" to mapOf("D" to 1L, "F" to 2L),
            "Mitsubishi" to mapOf("D" to 1L, "F" to 2L),
        )
        val failures = mutableListOf<String>()
        for ((protocol, params) in cases) {
            val result = encoder.encode(IrCode.Irp(protocol, params))
            if (result is IrResult.Failure) {
                failures.add("$protocol => ${result.error.message}")
                continue
            }
            val signal = (result as IrResult.Success).value
            if (signal.patternUs.isEmpty()) failures.add("$protocol: إشارة فارغة")
            if (signal.frequencyHz !in 25_000..60_000) failures.add("$protocol: تردد ${signal.frequencyHz}")
            if (signal.patternUs.any { it <= 0 }) failures.add("$protocol: مدد غير صالحة")
        }
        assertTrue("فشل ترميز: ${failures.joinToString()}", failures.isEmpty())
    }

    @Test
    fun `أكواد irdb تُحوَّل عبر بروتوكولها الصحيح`() {
        val code = IrCode.fromIrdb("NEC1", 7, -1, 2)
        val signal = encodeOk(code)
        assertTrue(signal.patternUs.size >= 66)

        val rc5 = encodeOk(IrCode.fromIrdb("RC5", 0, -1, 12))
        assertEquals(36_000, rc5.frequencyHz)
    }

    @Test
    fun `أسماء البروتوكولات مع اللاحقة تُحلّ`() {
        // بعض أكواد irdb تحمل أسماء مثل Sharp{1} أو JVC_squashed
        val signal = encodeOk(IrCode.Irp("Sharp{1}", mapOf("D" to 1L, "F" to 2L)))
        assertTrue(signal.patternUs.isNotEmpty())
    }

    @Test
    fun `NEC hex يتحول إلى إشارة`() {
        val signal = encodeOk(IrCode.NecHex(address = 0x20DF, command = 0x10))
        assertTrue(signal.patternUs.size >= 66)
    }

    @Test
    fun `البروتوكول غير الموجود يعطي خطأ عربياً واضحاً`() {
        val result = encoder.encode(IrCode.Irp("NotARealProtocol"))
        assertTrue(result is IrResult.Failure)
        val error = (result as IrResult.Failure).error
        assertTrue(error is IrError.UnsupportedProtocol)
        assertTrue(error.message.contains("غير موجود"))
    }

    @Test
    fun `كود IRP نصي كامل يُرمَّز`() {
        val signal = encodeOk(
            IrCode.IrpString(
                "{38.0k,564,lsb}<1,-1|1,-3>(8,-4,D:8,S:8,F:8,~F:8,1,-78)+",
                mapOf("D" to 1L, "S" to 1L, "F" to 2L),
            )
        )
        assertTrue(signal.patternUs.size >= 66)
    }
}
