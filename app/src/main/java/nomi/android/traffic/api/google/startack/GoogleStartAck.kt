package nomi.android.traffic.api.google.startack

import nomi.android.traffic.api.google.read.GoogleLines

/**
 * One short start line when Google guidance goes live. Same role as the
 * Naver start-ack; this cell never touches Naver code or the Google brief.
 */
object GoogleStartAck {

    private var wasLive = false
    private var spoken = false

    @Synchronized
    fun onScreen(live: Boolean): String? {
        val becameLive = live && !wasLive
        wasLive = live
        if (!becameLive || spoken) return null
        spoken = true
        return GoogleLines.startAck()
    }

    @Synchronized
    fun reset() {
        wasLive = false
        spoken = false
    }

    internal fun resetForTest() = reset()
}
