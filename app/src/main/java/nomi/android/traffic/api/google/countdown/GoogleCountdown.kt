package nomi.android.traffic.api.google.countdown

import nomi.android.traffic.api.google.read.GoogleClock
import nomi.android.traffic.api.google.read.GoogleLines
import nomi.android.traffic.api.google.read.GoogleSay
import nomi.android.traffic.api.google.read.GoogleStep

/**
 * 10 / 5 / 2 / 곧 while waiting. Minutes are Google's own departure clock
 * ("모모월드 · 오후 10:33 출발") minus now. Rungs already passed when a wait
 * notification is first seen stay silent, so the start briefing is not repeated.
 * After getting off, Google may skip "노선을 이용하세요" and show "환승" or
 * "탑승" instead. That clock starts the same ladder, and the current rung is
 * spoken because no wait briefing covered this bus.
 * Boarding after a wait stops the count. Riding or this-stop alighting stops it.
 */
object GoogleCountdown {

    private val rungs = listOf(10, 5, 2, 1)

    private var key: String? = null
    private var line = ""
    private var departAt = 0L
    private val passed = HashSet<Int>()
    private var afterWait = false
    private var riding = false
    private var leftVehicle = false

    val active: Boolean
        @Synchronized get() = key != null

    @Synchronized
    fun onStep(step: GoogleStep, nowMillis: Long): String? {
        when (step) {
            is GoogleStep.Wait -> {
                riding = false
                leftVehicle = false
                afterWait = true
                return openWait(step.line, step.stop, step.depart, nowMillis)
            }
            is GoogleStep.TransferWait -> {
                riding = false
                afterWait = false
                return openTransfer(step.line, step.stop, step.depart, nowMillis)
            }
            is GoogleStep.Board -> {
                if (afterWait && !leftVehicle) {
                    stopCount()
                    return null
                }
                if (riding && !leftVehicle) return null
                riding = false
                afterWait = false
                leftVehicle = false
                return openTransfer(step.line, step.stop, step.depart, nowMillis)
            }
            is GoogleStep.Ride -> {
                riding = true
                leftVehicle = false
                afterWait = false
                stopCount()
                return null
            }
            is GoogleStep.Alight -> {
                riding = true
                leftVehicle = true
                afterWait = false
                stopCount()
                return null
            }
            is GoogleStep.Arrived -> {
                stopCount()
                return null
            }
            is GoogleStep.Walk -> return null
        }
    }

    @Synchronized
    fun onTick(nowMillis: Long): String? {
        if (key == null) return null
        val left = minutesLeft(nowMillis) ?: return null
        if (left < -2) {
            stopCount()
            return null
        }
        val rung = rungs.lastOrNull { left <= it } ?: return null
        if (rung in passed) return null
        rungs.filter { it >= rung }.forEach { passed.add(it) }
        val named = GoogleSay.line(line)
        val minutes = maxOf(left, 1)
        if (named.endsWith("선") || named.contains("Line", ignoreCase = true) || named.contains("호선")) {
            return if (rung == 1) GoogleLines.trainSoon(named)
            else GoogleLines.trainInMinutes(named, minutes)
        }
        val bus = if (named.endsWith("번")) named else "${named}번"
        return if (rung == 1) GoogleLines.busSoon(bus)
        else GoogleLines.busInMinutes(bus, minutes)
    }

    @Synchronized
    fun reset() {
        stopCount()
        afterWait = false
        riding = false
        leftVehicle = false
    }

    private fun openWait(line: String, stop: String?, depart: String?, nowMillis: Long): String? {
        val clock = depart ?: return null
        val at = clockMillis(clock, nowMillis) ?: return null
        val next = "$line|${stop.orEmpty()}"
        if (next != key) {
            key = next
            this.line = line
            passed.clear()
            departAt = at
            minutesLeft(nowMillis)?.let { left -> rungs.filter { it >= left }.forEach { passed.add(it) } }
            return null
        }
        followClock(at, nowMillis, reopen = false)
        return onTick(nowMillis)
    }

    private fun openTransfer(line: String, stop: String?, depart: String?, nowMillis: Long): String? {
        val clock = depart ?: return null
        val at = clockMillis(clock, nowMillis) ?: return null
        val next = "$line|${stop.orEmpty()}"
        if (next != key) {
            key = next
            this.line = line
            passed.clear()
            departAt = at
            minutesLeft(nowMillis)?.let { left -> rungs.filter { it > left }.forEach { passed.add(it) } }
            return onTick(nowMillis)
        }
        val missed = nowMillis > departAt && at > departAt + 60_000L
        followClock(at, nowMillis, reopen = missed)
        return onTick(nowMillis)
    }

    private fun followClock(at: Long, nowMillis: Long, reopen: Boolean) {
        if (reopen) {
            passed.clear()
            departAt = at
            minutesLeft(nowMillis)?.let { left -> rungs.filter { it > left }.forEach { passed.add(it) } }
            return
        }
        departAt = at
    }

    private fun stopCount() {
        key = null
        line = ""
        departAt = 0L
        passed.clear()
    }

    private fun minutesLeft(nowMillis: Long): Int? {
        if (departAt <= 0L) return null
        val delta = departAt - nowMillis
        return if (delta >= 0) ((delta + 59_999L) / 60_000L).toInt() else -((-delta) / 60_000L).toInt()
    }

    private fun clockMillis(raw: String, nowMillis: Long): Long? =
        GoogleClock.millis(raw, nowMillis)

    internal fun resetForTest() = reset()
}
