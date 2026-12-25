package nomi.android.traffic.voice

/**
 * Keeps station names, bus numbers, and exit numbers unchanged while the rest
 * of an English guidance line is translated.
 */
object NameGuard {

    private val TOKEN = Regex("""QXQ(\d+)QXQ""")
    private val NUMBER = Regex("""\b(?:Line\s+)?(?:Exit\s+)?[A-Za-z]?\d{1,5}(?:-\d+)?[A-Za-z]?\b""")

    fun protect(text: String): Pair<String, List<String>> {
        val held = ArrayList<String>()
        var out = text
        for (name in EnglishStationNames.englishNames()) {
            if (name.length < 3) continue
            val pattern = Regex("""\b${Regex.escape(name)}\b""")
            out = pattern.replace(out) { match ->
                held += match.value
                "QXQ${held.lastIndex}QXQ"
            }
        }
        out = NUMBER.replace(out) { match ->
            held += match.value
            "QXQ${held.lastIndex}QXQ"
        }
        return out to held
    }

    fun restore(translated: String, held: List<String>): String? {
        if (held.isEmpty()) return translated
        var out = translated
        held.forEachIndexed { index, value ->
            val token = "QXQ${index}QXQ"
            if (!out.contains(token)) return null
            out = out.replace(token, value)
        }
        if (TOKEN.containsMatchIn(out)) return null
        return out
    }
}
