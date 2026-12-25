package nomi.android.traffic.voice

/** Languages ML Kit on-device translation can use. English is built in. */
object MlKitLangs {
    val CODES = setOf(
        "af", "ar", "be", "bg", "bn", "ca", "cs", "cy", "da", "de", "el", "en",
        "eo", "es", "et", "fa", "fi", "fr", "ga", "gl", "gu", "he", "hi", "hr",
        "ht", "hu", "id", "is", "it", "ja", "ka", "kn", "ko", "lt", "lv", "mk",
        "mr", "ms", "mt", "nl", "no", "pl", "pt", "ro", "ru", "sk", "sl", "sq",
        "sv", "sw", "ta", "te", "th", "tl", "tr", "uk", "ur", "vi", "zh",
    )

    fun normalize(raw: String?): String {
        val tag = raw.orEmpty().trim().lowercase()
        if (tag.isEmpty()) return ""
        val language = tag.substringBefore('-').substringBefore('_')
        return when (language) {
            "in" -> "id"
            "iw" -> "he"
            "nb", "nn" -> "no"
            "fil" -> "tl"
            else -> language
        }
    }

    fun supported(raw: String?): Boolean = normalize(raw) in CODES

    fun needsPack(raw: String?): Boolean {
        val code = normalize(raw)
        return code.isNotEmpty() && code != "ko" && code != "en" && code in CODES
    }
}
