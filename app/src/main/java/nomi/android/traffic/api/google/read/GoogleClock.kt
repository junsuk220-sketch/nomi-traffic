package nomi.android.traffic.api.google.read

import java.util.Calendar

/** Parses Google departure clocks in Korean or English. */
object GoogleClock {

    private val ko = Regex("""(오전|오후)\s*(\d{1,2}):(\d{2})""")
    private val en = Regex("""(?i)(?:(\d{1,2}):(\d{2})\s*(AM|PM)|(AM|PM)\s*(\d{1,2}):(\d{2}))""")

    fun millis(raw: String, nowMillis: Long): Long? {
        ko.find(raw)?.let { m ->
            val hour24 = m.groupValues[2].toInt() % 12 + if (m.groupValues[1] == "오후") 12 else 0
            return calendar(nowMillis, hour24, m.groupValues[3].toInt())
        }
        en.find(raw)?.let { m ->
            val amPm = m.groupValues[3].ifBlank { m.groupValues[4] }
            val hour = m.groupValues[1].ifBlank { m.groupValues[5] }.toInt()
            val minute = m.groupValues[2].ifBlank { m.groupValues[6] }.toInt()
            val hour24 = hour % 12 + if (amPm.equals("PM", ignoreCase = true)) 12 else 0
            return calendar(nowMillis, hour24, minute)
        }
        return null
    }

    private fun calendar(nowMillis: Long, hour24: Int, minute: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour24)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis < nowMillis - 12 * 3_600_000L) cal.add(Calendar.DAY_OF_YEAR, 1)
        return cal.timeInMillis
    }
}
