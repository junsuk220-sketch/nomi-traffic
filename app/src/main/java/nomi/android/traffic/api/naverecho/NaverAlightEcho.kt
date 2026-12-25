package nomi.android.traffic.api.naverecho

import nomi.android.traffic.voice.EnglishSpeech
import nomi.android.traffic.voice.VoiceLang

/**
 * English echo of Naver's own Korean alight and transfer lines.
 * Korean mode stays silent: Naver already speaks those lines.
 * English mode says the same action once, after Naver's Korean.
 * Own state only. Does not read other cells.
 */
object NaverAlightEcho {

    /** Wait for Naver's Korean sentence to finish before the English echo. */
    const val AFTER_NAVER_MS = 5_000L

    /** The first soon cue often has no stop name; the named line follows at once. */
    const val NAME_WAIT_MS = 400L

    data class Decision(
        val line: String? = null,
        val waitForName: Boolean = false,
    )

    private val spoken = linkedSetOf<String>()
    private var pendingSoonUnit: String? = null

    fun consider(title: String?, text: String?): Decision {
        if (!VoiceLang.english()) return Decision()
        val head = title?.trim().orEmpty()
        val body = text?.trim().orEmpty()
        if (head.isEmpty()) return Decision()

        transfer(head, body)?.let { return speakOnce(it) }
        alightNow(head, body)?.let { return speakOnce(it) }
        soon(head, body)?.let { cue ->
            if (spoken.any { it.startsWith("soon|") }) return Decision()
            if (cue.stop.isNullOrEmpty()) {
                pendingSoonUnit = cue.unit
                return Decision(waitForName = true)
            }
            pendingSoonUnit = null
            return speakOnce(cue)
        }
        return Decision()
    }

    /** Soon cue stayed nameless. Speak the action without inventing a stop. */
    fun flushPendingSoon(): String? {
        if (!VoiceLang.english()) {
            pendingSoonUnit = null
            return null
        }
        val unit = pendingSoonUnit ?: return null
        pendingSoonUnit = null
        return speakOnce(Cue(kind = "soon", unit = unit, stop = null)).line
    }

    fun reset() {
        spoken.clear()
        pendingSoonUnit = null
    }

    internal fun resetForTest() = reset()

    private fun speakOnce(cue: Cue): Decision {
        val key = when (cue.kind) {
            "door" -> "door|${cue.stop.orEmpty()}|${cue.extra.orEmpty()}"
            else -> "${cue.kind}|${cue.stop.orEmpty()}"
        }
        if (cue.kind == "soon" && !spoken.add("soon|${cue.stop.orEmpty()}")) return Decision()
        if (cue.kind != "soon" && !spoken.add(key)) return Decision()
        if (cue.kind == "soon") spoken.add("soon|")
        val line = lineOf(cue) ?: return Decision()
        return Decision(line = line)
    }

    private fun lineOf(cue: Cue): String? = when (cue.kind) {
        "soon" -> {
            val place = cue.stop?.let { EnglishSpeech.station(it) }
            if (place.isNullOrEmpty()) {
                "The next ${noun(cue.unit)} is coming up. Please prepare to get off."
            } else {
                "The next stop is $place. Please prepare to get off."
            }
        }
        "now" -> {
            val place = cue.stop?.let { EnglishSpeech.station(it) }
            val head = if (place.isNullOrEmpty()) {
                "This is the stop. Please get off here."
            } else {
                "This stop is $place. Please get off here."
            }
            val tail = cue.extra
            if (tail.isNullOrEmpty()) head else "$head $tail"
        }
        "door" -> cue.extra
        "transfer" -> {
            val bits = mutableListOf("Please get off here and transfer.")
            cue.extra?.let { bits.add(it) }
            bits.joinToString(" ")
        }
        else -> null
    }

    private fun soon(head: String, body: String): Cue? {
        val match = SOON_TITLE.matchEntire(head) ?: return null
        if (match.groupValues[1] != "1") return null
        val unit = match.groupValues[2]
        val named = NAMED_SOON.find(body)?.groupValues?.get(1)?.trim().orEmpty()
        val stop = named.takeIf { it.isNotEmpty() && !UNNAMED.matches(it) }
        return Cue(kind = "soon", unit = unit, stop = stop)
    }

    private fun alightNow(head: String, body: String): Cue? {
        ALIGHT_NAMED.matchEntire(head)?.let { match ->
            val detail = detailOf(body)
            val stop = match.groupValues[2].trim()
            if (detail != null && spoken.contains("now|$stop")) {
                return Cue(kind = "door", unit = match.groupValues[1], stop = stop, extra = detail)
            }
            return Cue(kind = "now", unit = match.groupValues[1], stop = stop, extra = detail)
        }
        ALIGHT_NOW.matchEntire(head)?.let { match ->
            val stop = body.takeIf { it.isNotEmpty() && !it.contains("내리는 문") }
            return Cue(kind = "now", unit = match.groupValues[1], stop = stop)
        }
        return null
    }

    private fun transfer(head: String, body: String): Cue? {
        val named = TRANSFER_NAMED.matchEntire(head)
        val plain = TRANSFER_PLAIN.matchEntire(head)
        val match = named ?: plain ?: return null
        val unit = match.groupValues[1]
        val stop = named?.groupValues?.get(2)?.trim()
            ?: body.takeIf { it.isNotEmpty() && !it.contains("내리는 문") && !it.contains("환승") }
        return Cue(kind = "transfer", unit = unit, stop = stop, extra = detailOf(body))
    }

    private fun detailOf(body: String): String? {
        if (body.isEmpty()) return null
        val parts = mutableListOf<String>()
        DOOR.find(body)?.groupValues?.get(1)?.let { side ->
            EnglishSpeech.door(side)?.let { parts.add("The doors are on your $it.") }
        }
        LINE.find(body)?.groupValues?.get(1)?.let { line ->
            parts.add("You can transfer to ${EnglishSpeech.line(line)}.")
        }
        EXIT.find(body)?.groupValues?.get(1)?.let { exit ->
            parts.add("Use exit $exit.")
        }
        return parts.joinToString(" ").ifEmpty { null }
    }

    private fun noun(unit: String): String =
        if (unit == "역") "station" else "stop"

    private data class Cue(
        val kind: String,
        val unit: String,
        val stop: String?,
        val extra: String? = null,
    )

    private val SOON_TITLE = Regex("""^하차까지\s*(\d+)\s*개\s*(정류장|역)$""")
    private val NAMED_SOON = Regex("""^(.+?)에서 하차$""")
    private val UNNAMED = Regex("""^(?:다음|이번)\s*(?:역|정류장)$""")
    private val ALIGHT_NOW = Regex("""^이번 (역|정류장)에서 하차$""")
    private val ALIGHT_NAMED = Regex("""^이번 (역|정류장)\((.+?)\)에서 하차$""")
    private val TRANSFER_NAMED = Regex("""^이번 (역|정류장)\((.+?)\)에서 하차 후 환승$""")
    private val TRANSFER_PLAIN = Regex("""^이번 (역|정류장)에서 하차 후 환승$""")
    private val DOOR = Regex("""내리는 문\s*:?\s*(왼쪽|오른쪽)""")
    private val LINE = Regex("""((?:\d+호선|GTX-[A-Z]|[가-힣A-Za-z0-9]+선))(?:으로|로) 환승""")
    private val EXIT = Regex("""(\d+)번 출구""")
}
