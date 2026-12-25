package nomi.android.traffic

import nomi.android.traffic.voice.VoiceLang
import nomi.product.nav.NavigationEventSource
import nomi.product.nav.RouteCard
import nomi.product.nav.RouteCardMode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object RouteCardCopy {

    private const val MINUTE_MS = 60_000L
    private const val DAY_MS = 24L * 60 * 60 * 1000

    fun providerLabel(source: NavigationEventSource): String = when (source) {
        NavigationEventSource.NAVER -> "Naver"
        NavigationEventSource.GOOGLE -> "Google"
    }

    fun modeLabel(mode: RouteCardMode): String = when (mode) {
        RouteCardMode.TRANSIT -> if (VoiceLang.korean()) "대중교통" else "Transit"
    }

    /** Card subtitle: transfer subway when known, else mode. */
    fun modeOrTransferLabel(card: RouteCard): String {
        val note = card.transferNote?.trim().orEmpty()
        if (note.isNotEmpty()) return note
        return modeLabel(card.mode)
    }

    fun detailLine(card: RouteCard): String {
        val note = card.transferNote?.trim().orEmpty()
        return if (note.isNotEmpty()) {
            "${providerLabel(card.provider)} · $note"
        } else {
            "${providerLabel(card.provider)} · ${modeLabel(card.mode)}"
        }
    }

    fun lastUsedLabel(
        atMillis: Long,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): String {
        val elapsed = nowMillis - atMillis
        val korean = VoiceLang.korean()
        if (elapsed < MINUTE_MS) return if (korean) "방금 전" else "Just now"
        val todayStart = startOfDay(nowMillis, timeZone)
        if (atMillis >= todayStart) {
            val format = SimpleDateFormat("HH:mm", if (korean) Locale.KOREA else Locale.ENGLISH)
            format.timeZone = timeZone
            val clock = format.format(Date(atMillis))
            return if (korean) "오늘 $clock" else "Today $clock"
        }
        val yesterdayStart = todayStart - DAY_MS
        if (atMillis >= yesterdayStart) return if (korean) "어제" else "Yesterday"
        val days = ((todayStart - startOfDay(atMillis, timeZone)) / DAY_MS).toInt()
        return if (korean) "${days}일 전" else "$days days ago"
    }

    private fun startOfDay(millis: Long, timeZone: TimeZone): Long {
        val calendar = Calendar.getInstance(timeZone)
        calendar.timeInMillis = millis
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }
}
