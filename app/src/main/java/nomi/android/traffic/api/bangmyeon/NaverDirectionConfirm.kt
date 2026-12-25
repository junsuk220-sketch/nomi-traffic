package nomi.android.traffic.api.bangmyeon

import nomi.android.traffic.NaverNearBoardNotice

/**
 * Pure: build one boarding-direction line for a Naver subway board.
 * Speaks only when the rider is at the boarding stop — not during the
 * walk-to-station preview.
 *
 * Field 2026-12-13: "방면정보를 확인하세요" never appears in a11y or notification
 * text. Near-board arrives as `승차역 부근…`, or the 302 title flips to
 * `정발산역 3호선 열차 승차` / `…도보 후 열차 승차` with `마두역 방면`.
 *
 * Example: near board + `마두역 방면` → `마두역, 마두역 방면으로 타시면 됩니다.`
 */
object NaverDirectionConfirm {

    private val naverCue = Regex("""방면\s*정보(?:를)?\s*확인하세요""")
    /** Whole blob is only the direction. */
    private val directionOnly = Regex("""^(.+?)방면$""")
    /** Direction with trailing HUD, e.g. `송정역 방면 빠른 하차: 5-2`. */
    private val directionInBlob = Regex("""([\p{L}·.\-]+(?:역)?)\s*방면""")
    private val subwayBoard = Regex("""호선.*승차|열차\s*승차""")
    /** FastCar-style 302 title: at / near the boarding sheet. */
    private val trainBoardTitle = Regex("""(?:도보\s*후\s*)?열차\s*승차""")

    fun hasCue(blobs: List<String>, nearBoardSeen: Boolean = false): Boolean {
        if (blobs.isEmpty()) return false
        val joined = blobs.joinToString(" ")
        if (naverCue.containsMatchIn(joined) || blobs.any { naverCue.containsMatchIn(it) }) {
            return placeOf(blobs) != null
        }
        if (!atBoarding(blobs, nearBoardSeen)) return false
        return placeOf(blobs) != null
    }

    fun hasSubwayBoard(blobs: List<String>): Boolean =
        blobs.any { subwayBoard.containsMatchIn(it) }

    /**
     * Near the boarding stop: Naver's `승차역 부근` scrap, the journey latch,
     * or a `열차 승차` board title. Plain `3호선 ○○역 승차` during `까지 걷기`
     * is not enough — that preview shows up too early on the walk.
     */
    fun atBoarding(blobs: List<String>, nearBoardSeen: Boolean = false): Boolean {
        if (blobs.any { NaverNearBoardNotice.isNearBoard(it) }) return true
        if (blobs.any { trainBoardTitle.containsMatchIn(it) }) return true
        if (nearBoardSeen && hasSubwayBoard(blobs)) return true
        return false
    }

    /**
     * @return the spoken line, or null when not at boarding / no usable 방면.
     */
    fun sentence(blobs: List<String>, nearBoardSeen: Boolean = false): String? {
        if (!hasCue(blobs, nearBoardSeen)) return null
        return line(placeOf(blobs) ?: return null)
    }

    fun line(place: String): String {
        val named = stationName(place)
        return if (nomi.android.traffic.voice.VoiceLang.english()) {
            "This train is bound for ${nomi.android.traffic.voice.EnglishSpeech.station(named)}."
        } else {
            "$named, $named 방면으로 타시면 됩니다."
        }
    }

    /** Spoken station label keeps `역` (마두 → 마두역). */
    internal fun stationName(place: String): String {
        val trimmed = place.trim()
        if (trimmed.isEmpty()) return trimmed
        return if (trimmed.endsWith("역")) trimmed else "${trimmed}역"
    }

    /** Prefer a short place name: `백석역 방면` / `백석 방면` → `백석`. */
    internal fun placeOf(blobs: List<String>): String? {
        for (blob in blobs) {
            val raw = blob.trim()
            if (raw.isEmpty()) continue
            val body = directionOnly.matchEntire(raw)?.groupValues?.get(1)?.trim()
                ?: directionInBlob.find(raw)?.groupValues?.get(1)?.trim()
                ?: continue
            val cleaned = body
                .substringBefore('.')
                .substringBefore('·')
                .trim()
            if (cleaned.isEmpty()) continue
            // Bus-stop style directions are not a subway 방면.
            if (cleaned.any { it.isDigit() } && !cleaned.endsWith("역")) continue
            val place = cleaned.removeSuffix("역").trim()
            if (place.length >= 2) return place
        }
        return null
    }
}
