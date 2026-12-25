package nomi.android.traffic.api.google.seat

import nomi.android.traffic.api.google.read.GoogleLines

/**
 * Occupancy words Google prints on the wait card. Mapped to the Naver seat
 * sentence shape. Survey checkboxes stay silent.
 */
object GoogleSeat {

    private val spoken = HashSet<String>()

    @Synchronized
    fun onScreen(blobs: List<String>, live: Boolean): String? {
        if (!live) return null
        val raw = blobs.map { it.trim() }.firstOrNull { occupancyOf(it) != null } ?: return null
        val (ko, en) = occupancyOf(raw) ?: return null
        if (!spoken.add(raw)) return null
        return GoogleLines.seat(ko, en)
    }

    @Synchronized
    fun reset() {
        spoken.clear()
    }

    internal fun resetForTest() = reset()

    private fun occupancyOf(blob: String): Pair<String, String>? = when {
        blob == "좌석 여유 많음" || blob == "좌석 여유 있음" ||
            blob.equals("Many seats available", ignoreCase = true) ||
            blob.equals("Seats available", ignoreCase = true) -> "여유" to "available"
        blob == "좌석과 입석 소량 남음" ||
            blob.equals("Some seats and standing room", ignoreCase = true) -> "보통" to "moderate"
        else -> null
    }
}
