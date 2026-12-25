package nomi.android.traffic.api.bangmyeon

import nomi.android.traffic.NaverNearBoardNotice
import nomi.android.traffic.NavigationEventVoice

/**
 * Host for [NaverDirectionConfirm]. Speaks through
 * [NavigationEventVoice.playDirectionConfirm] only — no NavigationEvent,
 * gate, or ladder.
 *
 * One speech per place name per live guidance (a multi-leg ride may board
 * more than one subway). Speaks only at the boarding stop (`승차역 부근` /
 * `열차 승차` sheet), not during the walk-to-station preview.
 */
object NaverDirectionConfirmShadow {

    private val spokenPlaces = linkedSetOf<String>()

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
        if (blobs.isEmpty()) return
        val nearBoardSeen = NaverNearBoardNotice.hasSeen()
        if (!NaverDirectionConfirm.hasCue(blobs, nearBoardSeen)) return
        val place = NaverDirectionConfirm.placeOf(blobs) ?: return
        if (!spokenPlaces.add(place)) return
        val text = NaverDirectionConfirm.line(place)
        NaverDirectionConfirmDebug.emit(
            "speak source=$source place=$place nearBoard=$nearBoardSeen text=$text now=$nowMs",
        )
        say(text)
    }

    @Synchronized
    fun reset() {
        spokenPlaces.clear()
    }
}
