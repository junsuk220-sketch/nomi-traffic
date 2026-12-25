package nomi.android.traffic.api.google.prepare

import nomi.android.traffic.api.google.read.GoogleStep

/**
 * Remaining count 2 is the stop before the previous stop, not 전역.
 * The get-off-next line is the 전역 cue, so this cell stays silent.
 */
object GooglePrepare {

    @Synchronized
    fun onStep(step: GoogleStep): String? = null

    @Synchronized
    fun reset() {
    }

    internal fun resetForTest() = reset()
}
