package nomi.android.traffic.api.bangmyeon

import nomi.android.traffic.NavigationEventVoice

/**
 * Host for [NaverDirectionConfirm]. One speech per live guidance. Speaks only
 * through [NavigationEventVoice.playDirectionConfirm] — no NavigationEvent,
 * no gate, no ladder.
 *
 * The cue may arrive on screen or in a Naver notification, and the 방면 may
 * only be on the screen, so a cue waits [CUE_WAIT_MS] for a 방면 to show.
 */
object NaverDirectionConfirmShadow {

    const val CUE_WAIT_MS = 60_000L

    private var spokenThisLive = false
    private var cueAtMs = 0L

    internal var say: (String) -> Unit = NavigationEventVoice::playDirectionConfirm

    fun onScreen(blobs: List<String>, live: Boolean, nowMs: Long = System.currentTimeMillis()) {
        if (!live) {
            reset()
            return
        }
        handle(blobs, "screen", nowMs)
    }

    /** Naver posts transit notifications only while guidance runs. */
    fun onNotification(cues: List<String>, nowMs: Long = System.currentTimeMillis()) {
        handle(cues, "notification", nowMs)
    }

    @Synchronized
    private fun handle(blobs: List<String>, source: String, nowMs: Long) {
        if (spokenThisLive) return
        if (NaverDirectionConfirm.hasCue(blobs)) {
            if (cueAtMs == 0L) NaverDirectionConfirmDebug.emit("cue_seen source=$source")
            cueAtMs = nowMs
        }
        if (cueAtMs == 0L) return
        if (nowMs - cueAtMs > CUE_WAIT_MS) {
            NaverDirectionConfirmDebug.emit("cue_expired source=$source")
            cueAtMs = 0L
            return
        }
        val place = NaverDirectionConfirm.placeOf(blobs) ?: return
        spokenThisLive = true
        cueAtMs = 0L
        val text = NaverDirectionConfirm.line(place)
        NaverDirectionConfirmDebug.emit("speak source=$source text=$text")
        say(text)
    }

    @Synchronized
    fun reset() {
        spokenThisLive = false
        cueAtMs = 0L
    }
}
