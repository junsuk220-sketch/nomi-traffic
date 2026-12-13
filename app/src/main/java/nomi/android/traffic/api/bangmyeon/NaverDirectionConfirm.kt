package nomi.android.traffic.api.bangmyeon

/**
 * Pure: when Naver itself says to check the boarding direction, build our one
 * line from the on-screen 방면. Touches no trip-start, ladder, or transfer state.
 *
 * Example: cue present + `백석역 방면` → `백석, 백석 방면입니다.`
 */
object NaverDirectionConfirm {

    private val naverCue = Regex("""방면\s*정보(?:를)?\s*확인하세요""")
    private val directionBlob = Regex("""^(.+?)방면$""")

    fun hasCue(blobs: List<String>): Boolean = blobs.any { naverCue.containsMatchIn(it) }

    /**
     * @return the spoken line, or null when the Naver cue or a usable 방면 is missing.
     */
    fun sentence(blobs: List<String>): String? {
        if (!hasCue(blobs)) return null
        return line(placeOf(blobs) ?: return null)
    }

    fun line(place: String): String = "$place, $place 방면입니다."

    /** Prefer a short place name: `백석역 방면` / `백석 방면` → `백석`. */
    internal fun placeOf(blobs: List<String>): String? {
        for (blob in blobs) {
            val match = directionBlob.matchEntire(blob.trim()) ?: continue
            val body = match.groupValues[1].trim()
                .substringBefore('.')
                .substringBefore('·')
                .trim()
            if (body.isEmpty()) continue
            // Bus-stop style directions are not a subway 방면 cue context.
            if (body.any { it.isDigit() } && !body.endsWith("역")) continue
            val place = body.removeSuffix("역").trim()
            if (place.length >= 2) return place
        }
        return null
    }
}
