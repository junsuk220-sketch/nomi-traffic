package nomi.android.traffic.api.google.next

import nomi.android.traffic.api.google.read.GoogleClock
import nomi.android.traffic.api.google.read.GoogleLines
import nomi.android.traffic.api.google.read.GoogleStep
import java.util.Calendar

/**
 * While waiting, speak the later "기타:" departure once — same role as Naver's
 * "다음은 …분 후" on the wait ladder. Minutes come only from the live screen.
 */
object GoogleNext {

    private val departClock = Regex("""^(오전|오후)\s*\d{1,2}:\d{2}에 출발$""")
    private val clock = Regex("""(오전|오후)\s*(\d{1,2}):(\d{2})""")
    private val minuteAfter = Regex("""(\d+)\s*분\s*\(\s*(?:실시간|예정|정시)\s*\)\s*후""")
    private val subwayLine = Regex("""호선|선$|GTX""")

    private var screen: Seen? = null
    private val spoken = HashSet<String>()

    private data class Seen(val minutes: Int, val subway: Boolean, val atMillis: Long)

    @Synchronized
    fun onScreen(blobs: List<String>, live: Boolean, nowMillis: Long) {
        if (!live) return
        val mins = nextMinutes(blobs, nowMillis) ?: return
        val subway = blobs.any { subwayLine.containsMatchIn(it.trim()) && !it.contains("버스") }
        screen = Seen(mins, subway, nowMillis)
    }

    @Synchronized
    fun onStep(step: GoogleStep, nowMillis: Long): String? {
        if (step !is GoogleStep.Wait) return null
        val seen = screen?.takeIf { nowMillis - it.atMillis in 0..SCREEN_FRESH_MILLIS } ?: return null
        if (seen.minutes < 1 || seen.minutes > 60) return null
        val key = "${step.line}|${step.stop.orEmpty()}|${seen.minutes}"
        if (!spoken.add(key)) return null
        val bus = !(seen.subway || step.line.any { !it.isDigit() && it != '-' })
        return GoogleLines.nextVehicle(bus, seen.minutes)
    }

    @Synchronized
    fun reset() {
        screen = null
        spoken.clear()
    }

    internal fun resetForTest() = reset()

    private fun nextMinutes(blobs: List<String>, nowMillis: Long): Int? {
        val start = blobs.indexOfFirst { departClock.matches(it.trim()) }
        if (start < 0) return null
        val primary = minutesUntil(blobs[start], nowMillis)
        val extra = blobs.drop(start + 1)
            .takeWhile { !departClock.matches(it.trim()) }
            .firstOrNull {
                val t = it.trim()
                t.startsWith("기타:") || t.startsWith("Also:", ignoreCase = true) ||
                    t.startsWith("Other:", ignoreCase = true)
            }
            ?: return null
        val other = minuteAfter.find(extra)?.groupValues?.get(1)?.toIntOrNull()
            ?: minutesUntil(extra, nowMillis)
            ?: return null
        if (other !in 1..60) return null
        if (primary != null && other <= primary) return null
        return other
    }

    private fun minutesUntil(raw: String, nowMillis: Long): Int? {
        val at = GoogleClock.millis(raw, nowMillis) ?: return null
        val delta = at - nowMillis
        if (delta < 0) return null
        return ((delta + 59_999L) / 60_000L).toInt()
    }

    private const val SCREEN_FRESH_MILLIS = 5 * 60_000L
}
