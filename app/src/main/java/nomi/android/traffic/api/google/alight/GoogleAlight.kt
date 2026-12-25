package nomi.android.traffic.api.google.alight

import nomi.android.traffic.api.google.read.GoogleLines
import nomi.android.traffic.api.google.read.GoogleStep

/**
 * This stop. Google's "다음 경유지" / "Next stop" is the previous stop.
 * Speak once when that cue reaches 0 minutes, or when the next notification
 * is the transfer, walk, or arrival that means the rider is off.
 */
object GoogleAlight {

    private val spoken = HashSet<String>()
    private var pendingStop: String? = null
    private var pendingNoun: String = "정류장"

    @Synchronized
    fun onStep(step: GoogleStep): String? {
        when (step) {
            is GoogleStep.Alight -> {
                if (!step.here) return null
                pendingStop = step.stop
                pendingNoun = step.unit ?: "정류장"
                if (step.minutes == 0) return speakThis()
                return null
            }
            is GoogleStep.TransferWait, is GoogleStep.Arrived, is GoogleStep.Walk -> {
                return speakThis()
            }
            else -> return null
        }
    }

    private fun speakThis(): String? {
        val stop = pendingStop ?: return null
        pendingStop = null
        if (!spoken.add(stop)) return null
        return GoogleLines.alightHere(stop, pendingNoun)
    }

    @Synchronized
    fun reset() {
        spoken.clear()
        pendingStop = null
        pendingNoun = "정류장"
    }

    internal fun resetForTest() = reset()
}
