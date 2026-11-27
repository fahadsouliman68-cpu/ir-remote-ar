package com.irremote.ar.core.data.model

/**
 * أسماء الماركات بالعربية والمرادفات.
 *
 * قاعدة irdb تسمّي بعض الماركات بأسماء إنجليزية مختلفة، وبعض الماركات الصينية
 * تُباع تحت عدة أسماء (مثل Midea/Coolix وGree/AUX/Chigo)، لذلك نربطها هنا.
 */
object BrandAliases {

    /** أسماء عربية للماركات الشائعة. */
    private val arabicNames: Map<String, String> = mapOf(
        "samsung" to "سامسونج",
        "lg" to "إل جي",
        "sony" to "سوني",
        "panasonic" to "باناسونيك",
        "toshiba" to "توشيبا",
        "sharp" to "شارب",
        "philips" to "فيليبس",
        "hisense" to "هايسنس",
        "tcl" to "تي سي إل",
        "skyworth" to "سكاي وورث",
        "changhong" to "تشانغهونغ",
        "konka" to "كونكا",
        "haier" to "هاير",
        "midea" to "ميديا",
        "gree" to "جري",
        "aux" to "أوكس",
        "chigo" to "تشيغو",
        "letv" to "لي تي في",
        "xiaomi" to "شاومي",
        "mi" to "شاومي",
        "huawei" to "هواوي",
        "daikin" to "دايكين",
        "carrier" to "كاريير",
        "sanyo" to "سانتوي",
        "hitachi" to "هيتاشي",
        "jvc" to "جي في سي",
        "mitsubishi" to "ميتسوبيشي",
        "nec" to "إن إي سي",
        "pioneer" to "بايونير",
        "denon" to "دينون",
        "onkyo" to "أونكيو",
        "yamaha" to "ياماها",
        "bose" to "بوز",
        "funai" to "فوناي",
        "grundig" to "جرونديج",
        "thomson" to "تومسون",
        "vestel" to "فيستل",
        "arçelik" to "أرسيليك",
        "beko" to "بيكو",
        "telefunken" to "تيليفونكن",
        "akai" to "أكاي",
        "daewoo" to "دايو",
        "nordmende" to "نوردمينده",
        "supra" to "سوبرا",
        "union" to "يونيون",
        "haier" to "هاير",
        "kelon" to "كيلون",
        "teco" to "تيكو",
        "changhong" to "تشانغهونغ",
        "rca" to "آر سي إيه",
        "insignia" to "إنسيجنيا",
        "vizio" to "فيزيو",
        "tcl" to "تي سي إل",
        "universal" to "عام",
        "generic" to "عام",
    )

    /** مجموعات المرادفات: أي اسم في المجموعة يشير إلى الماركة الأولى. */
    private val groups: List<List<String>> = listOf(
        listOf("midea", "coolix", "midea-coolix", "comfee", "carrier-coolix"),
        listOf("gree", "aux", "chigo", "tcl-ac", "kelon", "hisense-ac"),
        listOf("hisense", "hisense-electric"),
        listOf("skyworth", "coocaa", "skyworth-digital"),
        listOf("tcl", "tcl-technology", "tcl-king"),
        listOf("changhong", "chang-hong"),
        listOf("konka", "konka-group"),
        listOf("haier", "haier-group"),
        listOf("xiaomi", "mi", "redmi", "xiaomi-mi"),
        listOf("letv", "leeco"),
        listOf("samsung", "samsung-electronics"),
        listOf("lg", "goldstar"),
        listOf("sony", "sony-bravia"),
        listOf("panasonic", "national"),
        listOf("toshiba", "regza"),
        listOf("philips", "philips-magnavox"),
        listOf("sharp", "aquos"),
        listOf("daikin", "daikin-industries"),
        listOf("universal", "generic", "nobrand", "no-brand", "unknown", "عام", "غير معروف"),
    )

    fun normalize(value: String): String = value.lowercase()
        .replace("_", "")
        .replace("-", "")
        .replace(" ", "")
        .replace(".", "")
        .trim()

    /** الاسم العربي إن وُجد، وإلا الاسم الأصلي. */
    fun displayName(brand: String): String =
        arabicNames[normalize(brand)] ?: brand

    /** كل المرادفات المطبّعة لاسم ماركة معيّن (بما فيها الاسم نفسه). */
    fun synonyms(brand: String): Set<String> {
        val normalized = normalize(brand)
        val result = linkedSetOf(normalized)
        for (group in groups) {
            if (group.any { normalize(it) == normalized }) {
                group.forEach { result.add(normalize(it)) }
            }
        }
        arabicNames.forEach { (key, arabic) ->
            if (key == normalized) result.add(normalize(arabic))
        }
        return result
    }

    /** هل يطابق نص البحث هذه الماركة؟ (يدعم العربية والإنجليزية) */
    fun matches(brand: String, query: String): Boolean {
        if (query.isBlank()) return true
        val q = normalize(query)
        return synonyms(brand).any { it.contains(q) } || normalize(displayName(brand)).contains(q)
    }
}
