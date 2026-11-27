package com.irremote.ar.core.ir

/** نتيجة كل عمليات الأشعة تحت الحمراء، مع رسائل خطأ عربية واضحة. */
sealed class IrResult<out T> {
    data class Success<out T>(val value: T) : IrResult<T>()
    data class Failure(val error: IrError) : IrResult<Nothing>()

    val isSuccess: Boolean get() = this is Success

    fun getOrNull(): T? = (this as? Success)?.value
    fun errorOrNull(): IrError? = (this as? Failure)?.error

    inline fun <R> map(transform: (T) -> R): IrResult<R> = when (this) {
        is Success -> Success(transform(value))
        is Failure -> this
    }

    inline fun onSuccess(block: (T) -> Unit): IrResult<T> {
        if (this is Success) block(value)
        return this
    }

    inline fun onFailure(block: (IrError) -> Unit): IrResult<T> {
        if (this is Failure) block(error)
        return this
    }
}

/** أخطاء واضحة بالعربية تُعرض للمستخدم مباشرة. */
sealed class IrError(val message: String) {
    data object NoEmitter : IrError("هذا الجهاز لا يحتوي على مُرسِل أشعة تحت حمراء (IR).")
    data object PermissionDenied : IrError("لم يُمنح التطبيق صلاحية إرسال الأشعة تحت الحمراء.")
    data object EmitterBusy : IrError("مُرسِل الأشعة تحت الحمراء مشغول، حاول مرة أخرى.")
    data object UnsupportedCarrier : IrError("تردد الإرسال غير مدعوم في مُرسِل هذا الجهاز.")
    data class UnsupportedProtocol(val protocol: String) :
        IrError("البروتوكول «$protocol» غير موجود في قاعدة الأكواد.")
    data class InvalidCode(val details: String) : IrError("تعذّر فهم الكود: $details")
    data class EncodeFailed(val details: String) : IrError("تعذّر تحويل الكود إلى إشارة: $details")
    data class TransmitFailed(val details: String) : IrError("فشل إرسال الإشارة: $details")
    data class DeviceNotFound(val id: Long) : IrError("لم يتم العثور على الجهاز المطلوب.")
    data object NoCodesForButton : IrError("لا يوجد كود محفوظ لهذا الزر في هذا الجهاز.")
}
