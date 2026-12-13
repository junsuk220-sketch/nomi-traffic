package nomi.android.traffic

/**
 * Replaces the long Naver start briefing with one short line, said just before
 * the first 10·5·2·곧 of the trip (field 2026-11-24: on the tap it felt
 * disconnected from the ladder ~20s later).
 */
object GuidanceStartAck {
    const val LINE = "교통음성알림, 안내를 시작합니다."

    /** Flip to false to bring the long start briefing back. */
    const val MUTE_START_BRIEFING = true

    /** A slot armed this long ago with no ladder cue since is dropped. */
    const val PENDING_MS = 10 * 60_000L

    /**
     * Naver re-arms the trip start inside one ride (card swap, re-tap);
     * field 2026-12-04 said the line 6 times in one ride, twice 41 s apart.
     */
    const val REPEAT_GAP_MS = 5 * 60_000L
}

/**
 * Armed only by the trip-start briefing slot, taken by the first ladder cue.
 * Not re-armed by guidance end, so a ride says the line at most once.
 */
internal class StartAckSlot {
    private var armedAtMs = 0L
    private var lastSaidAtMs = 0L

    fun arm(nowMs: Long) {
        armedAtMs = nowMs
    }

    fun cancel() {
        armedAtMs = 0L
    }

    /** True once: the ack should be said now, before this ladder cue. */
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
