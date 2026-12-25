package nomi.android.traffic.api.google.read

/**
 * One Google Maps guidance notification, read as-is. Clocks stay in Google's own
 * words. Korean and English Google Maps titles are both accepted.
 */
sealed interface GoogleStep {
    val arrival: String?

    data class Walk(
        val minutes: Int,
        val distance: String?,
        val place: String?,
        val depart: String?,
        override val arrival: String?,
    ) : GoogleStep

    data class Wait(
        val line: String,
        val stop: String?,
        val depart: String?,
        override val arrival: String?,
    ) : GoogleStep

    data class Board(
        val line: String,
        val stop: String?,
        val depart: String?,
        override val arrival: String?,
    ) : GoogleStep

    /** "9711(으)로 환승" after getting off. Clock is Google's own. */
    data class TransferWait(
        val line: String,
        val stop: String?,
        val depart: String?,
        override val arrival: String?,
    ) : GoogleStep

    data class Arrived(
        val place: String?,
        override val arrival: String?,
    ) : GoogleStep

    data class Ride(
        val stop: String,
        val stopsLeft: Int?,
        val unit: String?,
        val minutes: Int?,
        override val arrival: String?,
    ) : GoogleStep

    data class Alight(
        val stop: String,
        val stopsLeft: Int?,
        val unit: String?,
        val minutes: Int?,
        val nextLine: String?,
        val nextClock: String?,
        override val arrival: String?,
        val here: Boolean = false,
    ) : GoogleStep
}

object GoogleStepReader {

    private val walkTitle = Regex(
        """^(?:도보\s*(\d+)분|Walk\s+(\d+)\s*min(?:ute)?s?)\s*(?:\(([^)]*)\))?$""",
        RegexOption.IGNORE_CASE,
    )
    private val waitTitle = Regex(
        """^(?:(.+?)\s*노선을 이용하세요\.?|Take\s+(?:the\s+)?(.+?)(?:\s+bus|\s+train)?\.?)$""",
        RegexOption.IGNORE_CASE,
    )
    private val boardTitle = Regex(
        """^(?:(.+?)\s*탑승|Board\s+(.+?)|(?:(.+?)\s+Board))$""",
        RegexOption.IGNORE_CASE,
    )
    private val transferTitle = Regex(
        """^(?:(.+?)\(으\)로 환승|Transfer\s+to\s+(.+))$""",
        RegexOption.IGNORE_CASE,
    )
    private val arrivedTitle = Regex(
        """^(?:도착|Arrived|You have arrived)$""",
        RegexOption.IGNORE_CASE,
    )
    private val rideTitle = Regex(
        """^(?:(.+?)까지 이동|(?:Ride|Head)\s+to\s+(.+?)|(?:Toward|Towards)\s+(.+))$""",
        RegexOption.IGNORE_CASE,
    )
    private val alightTitle = Regex(
        """^(?:(.+?)에서 하차|Get\s+off\s+at\s+(.+))$""",
        RegexOption.IGNORE_CASE,
    )
    private val placeDepart = Regex(
        """^(?:(.+?)\s*·\s*((?:오전|오후)\s*\d{1,2}:\d{2})\s*출발|(.+?)\s*·\s*(?:Departs?\s+)?(\d{1,2}:\d{2}\s*(?:AM|PM)|(?:AM|PM)\s*\d{1,2}:\d{2}))$""",
        RegexOption.IGNORE_CASE,
    )
    private val arrivalText = Regex(
        """^(?:((?:오전|오후)\s*\d{1,2}:\d{2})\s*도착|(?:Arrives?\s+)?(\d{1,2}:\d{2}\s*(?:AM|PM)|(?:AM|PM)\s*\d{1,2}:\d{2}))$""",
        RegexOption.IGNORE_CASE,
    )
    private val clockKo = Regex("""^(?:오전|오후)\s*\d{1,2}:\d{2}$""")
    private val clockEn = Regex("""(?i)^(?:\d{1,2}:\d{2}\s*(?:AM|PM)|(?:AM|PM)\s*\d{1,2}:\d{2})$""")
    private val count = Regex(
        """^(?:(정류장|역)\s*(\d+)개|(\d+)\s*(stops?|stations?))$""",
        RegexOption.IGNORE_CASE,
    )
    private val minutes = Regex("""^(?:(\d+)분|(\d+)\s*min(?:ute)?s?)$""", RegexOption.IGNORE_CASE)
    private val transfer = Regex(
        """^(?:(.+?)\(으\)로 환승|Transfer\s+to\s+(.+))$""",
        RegexOption.IGNORE_CASE,
    )

    fun read(title: String?, text: String?, subText: String?): GoogleStep? {
        val head = title?.trim().orEmpty()
        if (head.isEmpty()) return null
        val body = text?.trim().orEmpty()
        val arrival = subText?.trim()?.let { arrivalOf(it) }

        walkTitle.matchEntire(head)?.let { m ->
            val pd = placeDepartOf(body)
            return GoogleStep.Walk(
                minutes = m.groupValues[1].ifBlank { m.groupValues[2] }.toInt(),
                distance = m.groupValues[3].ifBlank { null },
                place = pd?.first,
                depart = pd?.second,
                arrival = arrival,
            )
        }
        waitTitle.matchEntire(head)?.let { m ->
            val line = m.groupValues[1].ifBlank { m.groupValues[2] }.trim()
            val pd = placeDepartOf(body)
            return GoogleStep.Wait(line, pd?.first, pd?.second, arrival)
        }
        transferTitle.matchEntire(head)?.let { m ->
            val line = m.groupValues[1].ifBlank { m.groupValues[2] }.trim()
            if (line.isEmpty()) return@let
            val pd = placeDepartOf(body)
            return GoogleStep.TransferWait(line, pd?.first, pd?.second, arrival)
        }
        if (arrivedTitle.matches(head)) {
            return GoogleStep.Arrived(body.ifBlank { null }, arrival)
        }
        alightTitle.matchEntire(head)?.let { m ->
            val stop = m.groupValues[1].ifBlank { m.groupValues[2] }.trim()
            val parts = segments(body)
            val next = parts.firstNotNullOfOrNull { transferLine(it) }
            val nextIndex = parts.indexOfFirst { transferLine(it) != null }
            val nextClock = parts.getOrNull(nextIndex + 1)?.takeIf { nextIndex >= 0 && isClock(it) }
            val c = parts.firstNotNullOfOrNull { countOf(it) }
            return GoogleStep.Alight(
                stop = stop,
                stopsLeft = c?.second,
                unit = c?.first,
                minutes = parts.firstNotNullOfOrNull { minutesOf(it) },
                nextLine = next,
                nextClock = nextClock,
                arrival = arrival,
                here = parts.any {
                    it == "다음 경유지" ||
                        it.equals("Your next stop", ignoreCase = true) ||
                        it.equals("Next stop", ignoreCase = true)
                },
            )
        }
        rideTitle.matchEntire(head)?.let { m ->
            val stop = m.groupValues.drop(1).firstOrNull { it.isNotBlank() }?.trim() ?: return@let
            val parts = segments(body)
            val c = parts.firstNotNullOfOrNull { countOf(it) }
            return GoogleStep.Ride(
                stop = stop,
                stopsLeft = c?.second,
                unit = c?.first,
                minutes = parts.firstNotNullOfOrNull { minutesOf(it) },
                arrival = arrival,
            )
        }
        boardTitle.matchEntire(head)?.let { m ->
            val line = m.groupValues.drop(1).firstOrNull { it.isNotBlank() }?.trim() ?: return@let
            val pd = placeDepartOf(body)
            return GoogleStep.Board(line, pd?.first, pd?.second, arrival)
        }
        return null
    }

    private fun segments(body: String): List<String> =
        body.split("·", "•").map { it.trim() }.filter { it.isNotEmpty() }

    private fun placeDepartOf(body: String): Pair<String, String>? {
        val m = placeDepart.matchEntire(body) ?: return null
        val place = m.groupValues[1].ifBlank { m.groupValues[3] }.trim()
        val depart = m.groupValues[2].ifBlank { m.groupValues[4] }.trim()
        if (place.isEmpty() || depart.isEmpty()) return null
        return place to depart
    }

    private fun arrivalOf(raw: String): String? {
        val m = arrivalText.matchEntire(raw.trim()) ?: return null
        return m.groupValues.drop(1).firstOrNull { it.isNotBlank() }
    }

    private fun isClock(raw: String): Boolean =
        clockKo.matches(raw) || clockEn.matches(raw.trim())

    private fun transferLine(raw: String): String? =
        transfer.matchEntire(raw)?.groupValues?.drop(1)?.firstOrNull { it.isNotBlank() }?.trim()

    private fun countOf(raw: String): Pair<String, Int>? {
        val m = count.matchEntire(raw.trim()) ?: return null
        val unitKo = m.groupValues[1]
        val nKo = m.groupValues[2]
        val nEn = m.groupValues[3]
        val unitEn = m.groupValues[4]
        return when {
            unitKo.isNotBlank() && nKo.isNotBlank() -> unitKo to nKo.toInt()
            nEn.isNotBlank() -> {
                val unit = if (unitEn.startsWith("station", ignoreCase = true)) "역" else "정류장"
                unit to nEn.toInt()
            }
            else -> null
        }
    }

    private fun minutesOf(raw: String): Int? {
        val m = minutes.matchEntire(raw.trim()) ?: return null
        return m.groupValues.drop(1).firstOrNull { it.isNotBlank() }?.toIntOrNull()
    }
}
