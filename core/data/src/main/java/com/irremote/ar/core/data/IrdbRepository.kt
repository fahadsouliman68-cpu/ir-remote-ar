package com.irremote.ar.core.data

import android.content.Context
import android.net.Uri
import com.irremote.ar.core.data.db.ImportedCodeDao
import com.irremote.ar.core.data.db.ImportedCodeEntity
import com.irremote.ar.core.data.model.BrandAliases
import com.irremote.ar.core.data.model.Buttons
import com.irremote.ar.core.data.model.DeviceType
import com.irremote.ar.core.ir.IrCode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import javax.inject.Inject
import javax.inject.Singleton

/**
 * قاعدة أكواد irdb المرفقة داخل التطبيق، تُقرأ من ملفات CSV محلية بدون إنترنت.
 *
 * كل ملف CSV يمثل نوع جهاز (tv, stb, ac, audio, fan, projector) وأعمدته:
 * `brand,model,button,protocol,device,subdevice,function`
 */
@Singleton
class IrdbRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val importedCodeDao: ImportedCodeDao,
) {

    data class Brand(
        val name: String,
        val displayName: String,
        val codeSetCount: Int,
        val hasPower: Boolean,
    )

    data class CodeSet(
        val key: String,
        val type: DeviceType,
        val brand: String,
        val model: String,
        val codes: Map<String, String>,
        val isUniversal: Boolean = false,
    ) {
        val powerCode: String? get() = codes["power"]
        val buttonCount: Int get() = codes.size

        fun irCode(buttonId: String): IrCode? = codes[buttonId]?.let { decodeCode(it) }
        fun powerIrCode(): IrCode? = irCode("power")
    }

    private data class TypeData(
        val brands: List<Brand>,
        val modelsByBrand: Map<String, List<CodeSet>>,
        val universalByBrand: Map<String, CodeSet>,
        val modelByKey: Map<String, CodeSet>,
    )

    private val mutex = Mutex()
    private val data = mutableMapOf<DeviceType, TypeData>()

    @Volatile
    private var loaded = false

    /** يحمّل قاعدة الأكواد مرة واحدة (من الذاكرة بعد ذلك). */
    suspend fun ensureLoaded() {
        if (loaded) return
        mutex.withLock {
            if (loaded) return
            withContext(Dispatchers.IO) {
                data.clear()
                val imported = runCatching { importedCodeDao.all() }.getOrDefault(emptyList())
                for (type in DeviceType.entries) {
                    val rows = readAsset(type) + imported.filter { it.type == type.key }.map { it.toRow() }
                    data[type] = buildType(type, rows)
                }
            }
            loaded = true
        }
    }

    /** بعد استيراد ملف جديد نعيد بناء القاعدة. */
    suspend fun invalidate() {
        loaded = false
        ensureLoaded()
    }

    fun brands(type: DeviceType): List<Brand> = data[type]?.brands.orEmpty()

    fun models(type: DeviceType, brand: String): List<CodeSet> =
        data[type]?.modelsByBrand?.get(brand).orEmpty()

    fun universal(type: DeviceType, brand: String): CodeSet? =
        data[type]?.universalByBrand?.get(brand)

    fun codeSet(key: String): CodeSet? {
        for (typeData in data.values) {
            typeData.modelByKey[key]?.let { return it }
        }
        return null
    }

    /** مرشحو البحث التلقائي: الكود الشامل للماركة ثم بقية أكوادها. */
    fun candidates(type: DeviceType, brand: String?, limit: Int = 60): List<CodeSet> {
        val typeData = data[type] ?: return emptyList()
        if (brand != null) {
            val universal = typeData.universalByBrand[brand]
            val models = typeData.modelsByBrand[brand].orEmpty()
            return (listOfNotNull(universal) + models).take(limit)
        }
        // ماركة غير معروفة: نجرّب الكود الشامل لأكثر الماركات شيوعاً.
        val universals = typeData.brands.mapNotNull { typeData.universalByBrand[it.name] }
        val extra = typeData.brands.take(8).flatMap { typeData.modelsByBrand[it.name].orEmpty().take(3) }
        return (universals + extra).distinctBy { it.key }.take(limit + 32)
    }

    /** كل المرشحين بلا حد (يُستخدم لعرض قائمة الأكواد كاملة). */
    fun allCandidateCount(type: DeviceType, brand: String?): Int =
        if (brand == null) data[type]?.modelByKey?.size ?: 0
        else (data[type]?.modelsByBrand?.get(brand)?.size ?: 0)

    suspend fun importCsv(uri: Uri): ImportResult = withContext(Dispatchers.IO) {
        val rows = mutableListOf<ImportedCodeEntity>()
        var skipped = 0
        try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.bufferedReader().readLines().forEachIndexed { index, line ->
                    if (index == 0 && line.contains("protocol", ignoreCase = true)) return@forEachIndexed
                    val parsed = parseCsvLine(line)
                    val type = DeviceType.fromKey(parsed?.type)
                    if (parsed == null || type == null) {
                        skipped++
                        return@forEachIndexed
                    }
                    rows.add(
                        ImportedCodeEntity(
                            type = type.key,
                            brand = parsed.brand,
                            model = parsed.model,
                            button = parsed.button,
                            protocol = parsed.protocol,
                            device = parsed.device,
                            subdevice = parsed.subdevice,
                            function = parsed.function,
                        )
                    )
                }
            } ?: return@withContext ImportResult(0, 0, "تعذّر فتح الملف")
        } catch (t: Throwable) {
            return@withContext ImportResult(0, 0, "تعذّر قراءة الملف: ${t.message}")
        }
        if (rows.isNotEmpty()) importedCodeDao.insertAll(rows)
        invalidate()
        ImportResult(rows.size, skipped, null)
    }

    data class ImportResult(val imported: Int, val skipped: Int, val error: String?)

    // ------------------------------------------------------------- internals

    private data class Row(
        val brand: String,
        val model: String,
        val button: String,
        val code: String,
    )

    private data class CsvRow(
        val type: String,
        val brand: String,
        val model: String,
        val button: String,
        val protocol: String,
        val device: Int,
        val subdevice: Int,
        val function: Int,
    )

    private fun ImportedCodeEntity.toRow(): Row = Row(
        brand = brand,
        model = model,
        button = button,
        code = encodeCode(protocol, device, subdevice, function),
    )

    private fun readAsset(type: DeviceType): List<Row> {
        val rows = mutableListOf<Row>()
        try {
            context.assets.open("irdb/${type.key}.csv").bufferedReader().use { reader: BufferedReader ->
                reader.lineSequence().drop(1).forEach { line ->
                    if (line.isBlank()) return@forEach
                    val parts = line.split(',')
                    if (parts.size < 7) return@forEach
                    val buttonId = Buttons.canonicalId(parts[2]) ?: return@forEach
                    val protocol = parts[3].trim()
                    if (protocol.isEmpty()) return@forEach
                    val device = parts[4].trim().toIntOrNull() ?: -1
                    val subdevice = parts[5].trim().toIntOrNull() ?: -1
                    val function = parts[6].trim().toIntOrNull() ?: -1
                    rows.add(
                        Row(
                            brand = parts[0].trim(),
                            model = parts[1].trim(),
                            button = buttonId,
                            code = encodeCode(protocol, device, subdevice, function),
                        )
                    )
                }
            }
        } catch (t: Throwable) {
            // ملف النوع غير موجود: نتجاهل بهدوء ويظهر النوع بدون أكواد.
        }
        return rows
    }

    private fun buildType(type: DeviceType, rows: List<Row>): TypeData {
        // brand -> model -> (button -> code)
        val byBrand = LinkedHashMap<String, LinkedHashMap<String, LinkedHashMap<String, String>>>()
        for (row in rows) {
            val models = byBrand.getOrPut(row.brand) { LinkedHashMap() }
            val buttons = models.getOrPut(row.model) { LinkedHashMap() }
            buttons.putIfAbsent(row.button, row.code)
        }

        val modelsByBrand = LinkedHashMap<String, List<CodeSet>>()
        val universalByBrand = LinkedHashMap<String, CodeSet>()
        val modelByKey = LinkedHashMap<String, CodeSet>()
        val brands = mutableListOf<Brand>()

        for ((brandName, models) in byBrand) {
            val brandSlug = slug(brandName)
            val sets = models.map { (modelName, codes) ->
                CodeSet(
                    key = "${type.key}|$brandSlug|${slug(modelName)}",
                    type = type,
                    brand = brandName,
                    model = modelName,
                    codes = codes,
                )
            }.sortedByDescending { it.buttonCount }
            modelsByBrand[brandName] = sets
            sets.forEach { modelByKey[it.key] = it }

            // الكود الشامل للماركة: أول كود متاح لكل زر من أكثر الأجهزة اكتمالاً.
            val merged = LinkedHashMap<String, String>()
            for (set in sets) {
                for ((button, code) in set.codes) merged.putIfAbsent(button, code)
            }
            val universal = CodeSet(
                key = "${type.key}|$brandSlug|__universal__",
                type = type,
                brand = brandName,
                model = "أكواد شاملة",
                codes = merged,
                isUniversal = true,
            )
            universalByBrand[brandName] = universal
            modelByKey[universal.key] = universal

            brands.add(
                Brand(
                    name = brandName,
                    displayName = BrandAliases.displayName(brandName),
                    codeSetCount = sets.size,
                    hasPower = merged.containsKey("power"),
                )
            )
        }

        brands.sortWith(compareByDescending<Brand> { it.hasPower }.thenByDescending { it.codeSetCount })
        return TypeData(brands, modelsByBrand, universalByBrand, modelByKey)
    }

    private fun slug(value: String): String = value.lowercase()
        .replace('|', '_')
        .replace('/', '_')
        .replace('\\', '_')
        .trim()

    companion object {
        private const val MAX_CODES_PER_SET = 80

        fun encodeCode(protocol: String, device: Int, subdevice: Int, function: Int): String =
            "$protocol|$device|$subdevice|$function"

        fun decodeCode(value: String): IrCode? {
            if (value.startsWith("pronto:")) return IrCode.Pronto(value.removePrefix("pronto:"))
            if (value.startsWith("irp:")) return IrCode.IrpString(value.removePrefix("irp:"))
            val parts = value.split('|')
            if (parts.size != 4) return null
            val device = parts[1].toIntOrNull() ?: -1
            val subdevice = parts[2].toIntOrNull() ?: -1
            val function = parts[3].toIntOrNull() ?: -1
            return IrCode.fromIrdb(parts[0], device, subdevice, function)
        }

        private fun parseCsvLine(line: String): CsvRow? {
            val parts = line.split(',')
            if (parts.size < 8) return null
            val type = parts[0].trim()
            val brand = parts[1].trim()
            val model = parts[2].trim()
            val button = parts[3].trim()
            val protocol = parts[4].trim()
            if (type.isEmpty() || brand.isEmpty() || protocol.isEmpty()) return null
            return CsvRow(
                type = type,
                brand = brand,
                model = model.ifEmpty { "أكواد مستوردة" },
                button = button,
                protocol = protocol,
                device = parts[5].trim().toIntOrNull() ?: -1,
                subdevice = parts[6].trim().toIntOrNull() ?: -1,
                function = parts[7].trim().toIntOrNull() ?: -1,
            )
        }
    }
}
