package nomi.android.traffic

import nomi.android.traffic.voice.VoiceLang

/**
 * Replaces the long Naver start briefing with one short line, said just before
 * the first 10·5·2·곧 of the trip.
 */
object GuidanceStartAck {
    /** Korean constant kept for logs/tests that pin Korean. */
    const val LINE_KO = "교통음성알림, 안내를 시작합니다."
    const val LINE_EN = "Transit voice alert. Guidance starting."

    fun line(): String = if (VoiceLang.english()) LINE_EN else LINE_KO

    @Deprecated("Use line()", ReplaceWith("line()"))
    val LINE: String get() = line()

    const val MUTE_START_BRIEFING = true
    const val PENDING_MS = 10 * 60_000L
    const val REPEAT_GAP_MS = 5 * 60_000L
}

internal class StartAckSlot {
    private var armedAtMs = 0L
    private var lastSaidAtMs = 0L

    fun arm(nowMs: Long) {
        armedAtMs = nowMs
    }

    fun cancel() {
        armedAtMs = 0L
    }

    fun take(nowMs: Long): Boolean {
        val armed = armedAtMs
        if (armed == 0L) return false
        armedAtMs = 0L
        if (nowMs - armed > GuidanceStartAck.PENDING_MS) return false
        if (lastSaidAtMs != 0L && nowMs - lastSaidAtMs < GuidanceStartAck.REPEAT_GAP_MS) return false
        lastSaidAtMs = nowMs
        return true
    }
}
