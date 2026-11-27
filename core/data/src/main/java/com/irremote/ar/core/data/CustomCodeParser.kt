package com.irremote.ar.core.data

import com.irremote.ar.core.ir.IrCode
import com.irremote.ar.core.ir.IrError
import com.irremote.ar.core.ir.IrResult

/** يحوّل نصاً أدخله المستخدم إلى [IrCode] حسب الصيغة المختارة. */
object CustomCodeParser {

    const val FORMAT_NEC = "nec"
    const val FORMAT_PRONTO = "pronto"
    const val FORMAT_IRP = "irp"

    fun parse(format: String, raw: String): IrResult<IrCode> {
        val text = raw.trim()
        if (text.isEmpty()) return IrResult.Failure(IrError.InvalidCode("النص فارغ"))
        return when (format) {
            FORMAT_PRONTO -> parsePronto(text)
            FORMAT_IRP -> parseIrp(text)
            else -> parseNec(text)
        }
    }

    private fun parsePronto(text: String): IrResult<IrCode> {
        val normalized = text.removePrefix("Pronto").removePrefix("pronto").trim()
        val words = normalized.split(Regex("[\\s,;]+")).filter { it.isNotBlank() }
        if (words.size < 6) {
            return IrResult.Failure(IrError.InvalidCode("كود Pronto يجب أن يحتوي على 6 كلمات سداسية على الأقل"))
        }
        val valid = words.all { it.removePrefix("0x").toIntOrNull(16) != null }
        if (!valid) {
            return IrResult.Failure(IrError.InvalidCode("Pronto يحتوي على رموز غير سداسية عشرية"))
        }
        return IrResult.Success(IrCode.Pronto(normalized))
    }

    private fun parseIrp(text: String): IrResult<IrCode> {
        if (!text.contains('{') || !text.contains('}')) {
            return IrResult.Failure(IrError.InvalidCode("كود IRP يجب أن يحتوي على أقواس { }"))
        }
        return IrResult.Success(IrCode.IrpString(text.removePrefix("IRP").trim()))
    }

    private fun parseNec(text: String): IrResult<IrCode> {
        val cleaned = text
            .removePrefix("NEC")
            .removePrefix("nec")
            .replace("0x", "", ignoreCase = true)
            .trim()

        val tokens = cleaned.split(Regex("[,:\\s]+")).filter { it.isNotBlank() }
        if (tokens.size >= 2) {
            val address = tokens[0].toIntOrNull(16)
            val command = tokens[1].toIntOrNull(16)
            val subdevice = if (tokens.size >= 3) tokens[2].toIntOrNull(16) else null
            if (address == null || command == null) {
                return IrResult.Failure(IrError.InvalidCode("قيم NEC يجب أن تكون سداسية عشرية"))
            }
            return IrResult.Success(IrCode.NecHex(address, command, subdevice))
        }

        val hex = cleaned.replace(" ", "")
        val value = hex.toLongOrNull(16)
            ?: return IrResult.Failure(IrError.InvalidCode("قيمة NEC غير صالحة"))
        return when (hex.length) {
            8 -> IrResult.Success(
                IrCode.NecHex(
                    address = (value shr 16).toInt() and 0xFFFF,
                    command = (value shr 8).toInt() and 0xFF,
                )
            )
            4 -> IrResult.Success(IrCode.NecHex(address = 0, command = value.toInt() and 0xFF))
            else -> IrResult.Failure(
                IrError.InvalidCode("استخدم 8 خانات (0x20DF10EF) أو عنواناً وأمراً مثل 4:8")
            )
        }
    }
}
