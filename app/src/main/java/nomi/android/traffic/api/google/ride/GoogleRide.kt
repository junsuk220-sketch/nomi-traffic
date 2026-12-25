package nomi.android.traffic.api.google.ride

import nomi.android.traffic.api.google.read.GoogleLines
import nomi.android.traffic.api.google.read.GoogleStep

/**
 * Riding toward one stop. Says the count once when the ride shows, then
 * get-off-next once when Google's count reaches 1, or when Google writes
 * "다음 경유지" / "Next stop" while minutes remain. Counts and minutes are
 * Google's own. "다음 경유지 · 0분" is this stop, not next.
 */
object GoogleRide {

    private var stop: String? = null
    private var startSpoken = false
    private var prepSpoken = false

    @Synchronized
    fun onStep(step: GoogleStep): String? {
        val target: String
        val left: Int?
        val unit: String?
        val minutes: Int?
        when (step) {
            is GoogleStep.Ride -> {
                target = step.stop; left = step.stopsLeft; unit = step.unit; minutes = step.minutes
            }
            is GoogleStep.Alight -> {
                target = step.stop; left = step.stopsLeft; unit = step.unit; minutes = step.minutes
            }
            else -> return null
        }
        if (stop != target) {
            stop = target
            startSpoken = false
            prepSpoken = false
        }
        val noun = unit ?: "정류장"
        val nextStopCue = step is GoogleStep.Alight && step.here && (minutes == null || minutes > 0)
        if (nextStopCue || (left != null && left <= 1)) {
            if (prepSpoken) return null
            prepSpoken = true
            startSpoken = true
            return GoogleLines.getOffNext(target, noun)
        }
        left ?: return null
        if (startSpoken || step !is GoogleStep.Ride) return null
        startSpoken = true
        return GoogleLines.rideStart(target, noun, left, minutes)
    }

    @Synchronized
    fun reset() {
        stop = null
        startSpoken = false
        prepSpoken = false
    }

    internal fun resetForTest() = reset()
}
