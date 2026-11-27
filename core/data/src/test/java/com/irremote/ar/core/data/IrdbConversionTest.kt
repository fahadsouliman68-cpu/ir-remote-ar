package com.irremote.ar.core.data

import com.irremote.ar.core.ir.IrCode
import com.irremote.ar.core.ir.IrResult
import com.irremote.ar.core.ir.IrpEncoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * اختبار طبقة تحويل أكواد irdb المحفوظة كنص مضغوط إلى إشارة IR قابلة للإرسال.
 * الصيغة المخزنة: protocol|device|subdevice|function
 */
class IrdbConversionTest {

    private val encoder = IrpEncoder()

    @Test
    fun `كود NEC1 من irdb يتحول إلى إشارة كاملة`() {
        val code = IrdbRepository.decodeCode("NEC1|1|1|2")
        assertTrue(code is IrCode.Irp)
        val result = encoder.encode(code!!)
        assertTrue(result is IrResult.Success)
        val signal = (result as IrResult.Success).value
        assertTrue(signal.patternUs.size >= 66)
        assertTrue(signal.frequencyHz in 36_000..40_000)
    }

    @Test
    fun `العنوان الفرعي -1 لا يُمرَّر للبروتوكول`() {
        val code = IrdbRepository.decodeCode("NEC1|2|-1|0") as IrCode.Irp
        assertEquals(2L, code.params["D"])
        assertTrue(!code.params.containsKey("S"))
        assertEquals(0L, code.params["F"])
    }

    @Test
    fun `كود Pronto المخزّن يُقرأ`() {
        val code = IrdbRepository.decodeCode("pronto:0000 006D 0002 0000 006D 006D 006D 006D")
        assertTrue(code is IrCode.Pronto)
    }

    @Test
    fun `كود تالف يُرفض بأمان`() {
        assertEquals(null, IrdbRepository.decodeCode("not-a-code"))
    }

    @Test
    fun `ترميز كود RC5 من irdb يعمل`() {
        val code = IrdbRepository.decodeCode("RC5|0|-1|12")!!
        val result = encoder.encode(code)
        assertTrue(result is IrResult.Success)
        assertEquals(36000, (result as IrResult.Success).value.frequencyHz)
    }
}
