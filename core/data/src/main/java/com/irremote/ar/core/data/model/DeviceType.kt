package com.irremote.ar.core.data.model

/** أنواع الأجهزة المدعومة، وكل نوع يقابل ملف CSV في قاعدة irdb. */
enum class DeviceType(
    val key: String,
    val label: String,
    val emoji: String,
    val description: String,
    val gradientStart: Long,
    val gradientEnd: Long,
) {
    TV("tv", "تلفزيون", "📺", "شاشات وتلفزيونات قديمة وحديثة", 0xFF2A4B8D, 0xFF4F7CFF),
    STB("stb", "رسيفر", "📡", "رسيفرات ستالايت وكيبل وبوكسات", 0xFF11695A, 0xFF22C1A4),
    AC("ac", "مكيّف", "❄️", "مكيّفات سبليت وشباك", 0xFF1A5A88, 0xFF23C6E8),
    Audio("audio", "صوتيات", "🔊", "مكبرات وأنظمة صوت ودي في دي", 0xFF43276F, 0xFFB06CFF),
    Fan("fan", "مروحة", "🌀", "مراوح كهربائية", 0xFF7A4A12, 0xFFFFB020),
    Projector("projector", "بروجكتر", "📽️", "أجهزة عرض", 0xFF71213A, 0xFFFF6B8B);

    companion object {
        fun fromKey(key: String?): DeviceType? = entries.firstOrNull { it.key == key }
    }
}

/** زر في الريموت: معرّف ثابت + تسمية عربية + أسماء بديلة في قاعدة الأكواد. */
data class RemoteButton(
    val id: String,
    val label: String,
    val aliases: List<String> = emptyList(),
)

/**
 * الأزرار القياسية. تُطابق أسماء الأزرار في قاعدة irdb (LIRC وأسماء أخرى)
 * بعد التطبيع عبر [normalizeKey].
 */
object Buttons {

    val power = RemoteButton("power", "تشغيل", listOf("power", "pow", "standby", "togglepower", "poweron", "onoff"))

    val dpad = listOf(
        RemoteButton("up", "أعلى", listOf("up", "cursorup", "arrowup", "menuup")),
        RemoteButton("down", "أسفل", listOf("down", "cursordown", "arrowdown", "menudown")),
        RemoteButton("left", "يسار", listOf("left", "cursorleft", "arrowleft", "menuleft")),
        RemoteButton("right", "يمين", listOf("right", "cursorright", "arrowright", "menuright")),
        RemoteButton("ok", "موافق", listOf("ok", "enter", "select", "keyok", "confirm")),
    )

    val navigation = listOf(
        RemoteButton("back", "رجوع", listOf("back", "return", "keyback", "previousmenu")),
        RemoteButton("menu", "القائمة", listOf("menu", "keymenu", "mainmenu")),
        RemoteButton("home", "الرئيسية", listOf("home", "keyhome", "smart", "smarttv")),
        RemoteButton("exit", "خروج", listOf("exit", "keyexit", "cancel")),
        RemoteButton("info", "معلومات", listOf("info", "keyinfo", "display", "status")),
        RemoteButton("guide", "الدليل", listOf("guide", "keyguide", "epg")),
    )

    val volume = listOf(
        RemoteButton("vol_up", "صوت +", listOf("volumeup", "volup", "keyvolumeup", "volumeplus", "volplus")),
        RemoteButton("vol_down", "صوت −", listOf("volumedown", "voldown", "keyvolumedown", "volumeminus", "volminus")),
        RemoteButton("mute", "كتم", listOf("mute", "keymute", "muting", "silence")),
    )

    val channels = listOf(
        RemoteButton("ch_up", "قناة +", listOf("channelup", "chup", "keychannelup", "programup", "chanup")),
        RemoteButton("ch_down", "قناة −", listOf("channeldown", "chdown", "keychanneldown", "programdown", "chandown")),
        RemoteButton("last_ch", "القناة السابقة", listOf("lastchannel", "prech", "previouschannel", "recall", "flashback")),
    )

    val numbers: List<RemoteButton> = (0..9).map { digit ->
        RemoteButton("num_$digit", digit.toString(), listOf(digit.toString(), "key$digit", "num$digit", "digit$digit"))
    }

    val media = listOf(
        RemoteButton("play", "تشغيل", listOf("play", "keyplay", "playpause")),
        RemoteButton("pause", "إيقاف مؤقت", listOf("pause", "keypause")),
        RemoteButton("stop", "إيقاف", listOf("stop", "keystop")),
        RemoteButton("rewind", "إرجاع", listOf("rewind", "keyrewind", "reverse", "skipbackward")),
        RemoteButton("ff", "تقديم", listOf("fastforward", "ff", "keyfastforward", "forward", "skipforward")),
        RemoteButton("prev", "السابق", listOf("previous", "prev", "previoustrack", "keyprevious")),
        RemoteButton("next", "التالي", listOf("next", "nexttrack", "keynext")),
    )

    val inputs = listOf(
        RemoteButton("input", "المصدر", listOf("input", "source", "keyinput", "tvav", "av", "inputselect")),
        RemoteButton("settings", "الإعدادات", listOf("settings", "setup", "keysettings", "preferences")),
        RemoteButton("aspect", "نسبة الصورة", listOf("aspect", "ratio", "zoom", "pictureformat", "screenformat")),
        RemoteButton("subtitle", "الترجمة", listOf("subtitle", "subtitles", "caption", "cc")),
        RemoteButton("text", "الكتابة", listOf("text", "teletext", "keytext")),
        RemoteButton("sleep", "مؤقت النوم", listOf("sleep", "sleeptimer", "timer")),
    )

    val acButtons = listOf(
        RemoteButton("power", "تشغيل", listOf("power", "pow", "standby", "onoff")),
        RemoteButton("temp_up", "حرارة +", listOf("tempup", "temperatureup", "tempplus", "up")),
        RemoteButton("temp_down", "حرارة −", listOf("tempdown", "temperaturedown", "tempminus", "down")),
        RemoteButton("mode", "الوضع", listOf("mode", "operationmode", "function")),
        RemoteButton("fan", "المروحة", listOf("fan", "fanspeed", "windspeed", "wind")),
        RemoteButton("swing", "التأرجح", listOf("swing", "swingv", "swingh", "louver", "airflow")),
    )

    val all: List<RemoteButton> =
        (listOf(power) + dpad + navigation + volume + channels + numbers + media + inputs)
            .distinctBy { it.id }

    fun byId(id: String): RemoteButton? = all.firstOrNull { it.id == id }

    /** تطبيع اسم زر قادم من قاعدة الأكواد. */
    fun normalizeKey(raw: String): String {
        val cleaned = raw.lowercase()
            .removePrefix("key_")
            .removePrefix("key")
            .replace("_", "")
            .replace("-", "")
            .replace(" ", "")
            .replace(".", "")
        return cleaned
    }

    private val aliasToId: Map<String, String> by lazy {
        val map = HashMap<String, String>()
        for (button in all + acButtons) {
            map[normalizeKey(button.id)] = button.id
            for (alias in button.aliases) {
                val key = normalizeKey(alias)
                if (key.isNotEmpty()) map.putIfAbsent(key, button.id)
            }
        }
        // تطابقات إضافية شائعة في قاعدة irdb.
        map["poweron"] = "power"
        map["poweroff"] = "power"
        map["power toggle"] = "power"
        map["volup"] = "vol_up"
        map["voldown"] = "vol_down"
        map["chup"] = "ch_up"
        map["chdown"] = "ch_down"
        map["fastforward"] = "ff"
        map["rew"] = "rewind"
        map["prevch"] = "last_ch"
        map["0"] = "num_0"
        map
    }

    /** يحوّل اسم زر من قاعدة irdb إلى معرّف الزر القياسي، أو null إن لم يكن مهماً. */
    fun canonicalId(irdbName: String): String? {
        val normalized = normalizeKey(irdbName)
        if (normalized.isEmpty()) return null
        aliasToId[normalized]?.let { return it }
        // أرقام عربية/لاتينية مفردة
        if (normalized.length == 1 && normalized[0] in '0'..'9') return "num_${normalized[0]}"
        return null
    }
}
