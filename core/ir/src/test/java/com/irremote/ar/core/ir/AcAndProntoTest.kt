package com.irremote.ar.core.ir

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AcAndProntoTest {

    @Test
    fun `Gree ينتج إطاراً كاملاً 38 كيلوهرتز`() {
        val state = AcState(power = true, mode = AcMode.Cool, temperature = 24, fan = AcFan.Auto)
        val signal = AcEncoder.encode(AcProtocol.Gree, state)
        assertEquals(38000, signal.frequencyHz)
        // 2 للترويسة + 8 بايت × 8 بتات × 2 + 2 للفاصل
        assertEquals(2 + 8 * 8 * 2 + 2, signal.patternUs.size)
        assertEquals(9000, signal.patternUs[0])
        assertEquals(4500, signal.patternUs[1])
    }

    @Test
    fun `تغيير الحرارة أو الوضع يغيّر إشارةgree`() {
        val base = AcState(temperature = 24, mode = AcMode.Cool, fan = AcFan.Auto)
        val cooler = base.copy(temperature = 18)
        val heater = base.copy(mode = AcMode.Heat)
        val a = AcEncoder.encode(AcProtocol.Gree, base).patternUs
        val b = AcEncoder.encode(AcProtocol.Gree, cooler).patternUs
        val c = AcEncoder.encode(AcProtocol.Gree, heater).patternUs
        assertTrue("الحرارة لم تؤثر على الإشارة", !a.contentEquals(b))
        assertTrue("الوضع لم يؤثر على الإشارة", !a.contentEquals(c))
    }

    @Test
    fun `Coolix يرسل إطارين مع بايت معكوس`() {
        val signal = AcEncoder.encode(
            AcProtocol.Coolix,
            AcState(power = true, mode = AcMode.Cool, temperature = 22, fan = AcFan.High),
        )
        assertEquals(38000, signal.frequencyHz)
        assertEquals(2 * (2 + 6 * 16 + 2), signal.patternUs.size)
    }

    @Test
    fun `إطفاء Coolix يستخدم كود الإيقاف الخاص`() {
        val on = AcEncoder.encode(AcProtocol.Coolix, AcState(power = true)).patternUs
        val off = AcEncoder.encode(AcProtocol.Coolix, AcState(power = false)).patternUs
        assertNotEquals(on.toList(), off.toList())
    }

    @Test
    fun `Midea ينتج 48 بت`() {
        val signal = AcEncoder.encode(AcProtocol.Midea, AcState(temperature = 20))
        assertEquals(38000, signal.frequencyHz)
        assertEquals(2 + 48 * 2 + 2, signal.patternUs.size)
    }

    @Test
    fun `حالة المكيف تحترم حدود الحرارة`() {
        val hot = AcState(temperature = 30).withTemperature(5)
        assertEquals(AcState.MAX_TEMP, hot.temperature)
        val cold = AcState(temperature = 16).withTemperature(-5)
        assertEquals(AcState.MIN_TEMP, cold.temperature)
    }

    @Test
    fun `Pronto بصيغة 0000 يُحلَّل إلى تردد ومدد`() {
        val pronto = "0000 006D 0002 0000 006D 006D 006D 006D"
        val result = ParserFacade.parsePronto(pronto)
        assertTrue(result is IrResult.Success)
        val signal = (result as IrResult.Success).value
        assertTrue(signal.frequencyHz in 37_000..39_000)
        assertEquals(4, signal.patternUs.size)
        assertTrue(signal.patternUs.all { it > 0 })
    }

    @Test
    fun `Pronto الخاطئ يعطي خطأ واضحاً`() {
        val result = ParserFacade.parsePronto("hello world")
        assertTrue(result is IrResult.Failure)
        assertTrue((result as IrResult.Failure).error is IrError.InvalidCode)
    }
}

/** غلاف صغير لاختبار محلّل Pronto عبر الواجهة العامة. */
object ParserFacade {
    fun parsePronto(text: String): IrResult<IrSignalData> = ProntoParser.parse(text)
}
