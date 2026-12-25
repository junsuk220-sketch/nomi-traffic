package nomi.android.traffic.voice

/**
 * English speech for foreigners. Station and line names follow the sign
 * spelling that Seoul subway English announcements read. Korean guidance
 * sentences are not changed here.
 */
object EnglishSpeech {

    fun station(raw: String): String {
        val cleaned = cleanPlace(raw)
        if (cleaned.isEmpty()) return cleaned
        EnglishStationNames.station(cleaned)?.let { return it }
        val stem = cleaned.removeSuffix("역")
        EnglishStationNames.station(stem)?.let { return it }
        return RevisedRomanization.romanize(stem.ifEmpty { cleaned })
    }

    fun line(raw: String): String {
        val cleaned = raw.trim().removeSuffix("번")
        EnglishStationNames.line(cleaned)?.let { return it }
        if (cleaned.any { it in '가'..'힣' }) return RevisedRomanization.romanize(cleaned)
        return cleaned
    }

    fun bound(raw: String): String {
        val cleaned = raw.trim()
            .removeSuffix("방면")
            .removeSuffix("행")
            .trim()
        return when (cleaned) {
            "내선순환" -> "the inner circle"
            "외선순환" -> "the outer circle"
            "응암순환" -> "Eungam"
            "급행" -> "express"
            "일반" -> "local"
            else -> station(cleaned)
        }
    }

    fun minutes(count: Int): String =
        if (count == 1) "1 minute" else "$count minutes"

    fun seats(status: String): String = when (status.trim()) {
        "여유" -> "available"
        "보통" -> "moderate"
        "혼잡" -> "crowded"
        else -> status.trim()
    }

    fun door(side: String): String? = when (side.trim()) {
        "왼쪽", "좌측" -> "left"
        "오른쪽", "우측" -> "right"
        else -> null
    }

    /**
     * Route key a briefing is pinned by. English lines say `Line 3` and
     * `Bus M7412`; the trip lock still keys them as `3호선` and `M7412`.
     */
    fun routeKey(sentence: String): String? {
        val text = sentence.trim()
        BUS.find(text)?.let { return it.groupValues[1] }
        EnglishStationNames.lineFromEnglish(text)?.let { return it }
        return null
    }

    /** Last pass before English TTS. Any leftover Hangul is read as a name. */
    fun forSpeech(text: String): String {
        var spoken = text
        spoken = NUMBERED_LINE.replace(spoken) { "Line ${it.groupValues[1]}" }
        spoken = HANGUL_BOUND.replace(spoken) { bound(it.groupValues[1]) }
        spoken = HANGUL_DIRECTION.replace(spoken) { station(it.groupValues[1]) }
        spoken = HANGUL_STATION.replace(spoken) { station(it.value) }
        spoken = ROUTE_BUN.replace(spoken) { it.groupValues[1] }
        spoken = HANGUL_RUN.replace(spoken) { run ->
            EnglishStationNames.station(run.value)
                ?: EnglishStationNames.line(run.value)
                ?: RevisedRomanization.romanize(run.value)
        }
        return spoken.replace(Regex("""\s{2,}"""), " ").trim()
    }

    private fun cleanPlace(raw: String): String =
        raw.trim()
            .replace(PAREN, "")
            .removeSuffix("방면")
            .trim()

    private val PAREN = Regex("""\([^)]*\)""")
    private val BUS = Regex("""(?i)\bBus\s+([A-Za-z]?\d{1,5}(?:-\d+)?[A-Za-z]?)\b""")
    private val NUMBERED_LINE = Regex("""(\d+)호선""")
    private val HANGUL_BOUND = Regex("""([가-힣0-9]+)행""")
    private val HANGUL_DIRECTION = Regex("""([가-힣0-9·.\-]+)방면""")
    private val HANGUL_STATION = Regex("""[가-힣0-9·.\-]+역""")
    private val ROUTE_BUN = Regex("""([A-Za-z]?\d{1,5}(?:-\d+)?[A-Za-z]?)번""")
    private val HANGUL_RUN = Regex("""[가-힣]+""")
}
