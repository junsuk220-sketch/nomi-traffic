package nomi.android.traffic.api.google.direction

import nomi.android.traffic.api.google.read.GoogleLines

/**
 * Subway board direction from the live Google screen. One place per trip.
 */
object GoogleDirection {

    private val directionOnly = Regex("""^(.+?)방면$""")
    private val directionInBlob = Regex("""([\p{L}·.\-]+(?:역)?)\s*방면""")
    private val directionEn = Regex("""(?i)^(?:toward|towards)\s+(.+)$""")
    private val walkAbout = Regex("""(?i)(?:도보\s*약\s*(\d+)\s*분|walk\s+about\s+(\d+)\s*min)""")
    private val passageEnter = Regex("""(?i)(?:(\d+)\s*통해\s*들어가기|enter\s+(?:via|through)\s+(?:exit\s+)?(\d+))""")
    private val remaining = Regex("""(?i)(?:(?:정류장|역)\s*(\d+)개|(\d+)\s*(?:stops?|stations?))""")
    private val subwayLine = Regex("""(?i)^(\d+호선|[가-힣A-Za-z0-9]+선|GTX-[A-Za-z]|\d+\s*line)$""")
    private val subwayLabeled = Regex("""(?i)^(?:지하철|subway|metro)[,:\s]+(.+)$""")

    private val spoken = HashSet<String>()

    @Synchronized
    fun onScreen(blobs: List<String>, live: Boolean): String? {
        if (!live) return null
        if (!maySpeak(blobs)) return null
        if (!hasSubway(blobs)) return null
        val place = placeOf(blobs) ?: return null
        if (!spoken.add(place)) return null
        return GoogleLines.direction(place)
    }

    @Synchronized
    fun reset() {
        spoken.clear()
    }

    internal fun resetForTest() = reset()

    private fun maySpeak(blobs: List<String>): Boolean {
        val rem = blobs.mapNotNull { remaining.find(it)?.groupValues?.drop(1)?.firstOrNull { g -> g.isNotBlank() }?.toIntOrNull() }.minOrNull()
        if (rem != null && rem >= 2) return false
        val walkMin = blobs.firstNotNullOfOrNull {
            walkAbout.find(it)?.groupValues?.drop(1)?.firstOrNull { g -> g.isNotBlank() }?.toIntOrNull()
        }
        if (walkMin != null && walkMin > 2) return false
        return walkMin != null || blobs.any { passageEnter.containsMatchIn(it) }
    }

    private fun hasSubway(blobs: List<String>): Boolean =
        blobs.any {
            subwayLine.matches(it.trim()) || subwayLabeled.matches(it.trim())
        }

    internal fun placeOf(blobs: List<String>): String? {
        for (blob in blobs) {
            val raw = blob.trim()
            if (raw.isEmpty()) continue
            val body = directionOnly.matchEntire(raw)?.groupValues?.get(1)?.trim()
                ?: directionInBlob.find(raw)?.groupValues?.get(1)?.trim()
                ?: directionEn.matchEntire(raw)?.groupValues?.get(1)?.trim()
                ?: continue
            val cleaned = body.substringBefore('.').substringBefore('·').trim()
                .removeSuffix("역").removeSuffix(" Station").removeSuffix(" station").trim()
            if (cleaned.isEmpty()) continue
            if (cleaned.any { it.isDigit() } && !cleaned.endsWith("역")) continue
            if (cleaned.length >= 2) return cleaned
        }
        return null
    }
}
