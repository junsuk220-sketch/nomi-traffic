package nomi.android.traffic.api.naverecho

import android.os.Handler
import android.os.Looper
import nomi.android.traffic.NavigationEventVoice
import nomi.android.traffic.api.google.read.GoogleCellLog
import java.io.File

/**
 * Host for [NaverAlightEcho]. Reads Naver 302 titles and speaks the English
 * echo after Naver's Korean. Korean mode produces no line.
 */
object NaverAlightEchoShadow {

    private val log = GoogleCellLog("NAVER_ECHO", "nomi-naver-echo.log")
    private val main = Handler(Looper.getMainLooper())
    private val pending = mutableListOf<Runnable>()
    private var nameWait: Runnable? = null
    private var generation = 0

    fun attach(filesDir: File) = log.attach(filesDir)

    fun tick(
        title: String?,
        text: String?,
        bigText: String? = null,
        primary: String? = null,
        secondary: String? = null,
    ) {
        val decision = firstDecision(title, text, bigText, primary, secondary)
        if (decision.waitForName) {
            armNameWait()
            return
        }
        val line = decision.line ?: return
        cancelNameWait()
        schedule(line)
    }

    fun reset() {
        generation += 1
        cancelNameWait()
        pending.forEach { main.removeCallbacks(it) }
        pending.clear()
        NaverAlightEcho.reset()
        log.emit("reset")
    }

    private fun firstDecision(
        title: String?,
        text: String?,
        bigText: String?,
        primary: String?,
        secondary: String?,
    ): NaverAlightEcho.Decision {
        val pairs = listOf(
            title to text,
            title to bigText,
            primary to secondary,
        )
        var waiting = false
        for ((head, body) in pairs) {
            val decision = NaverAlightEcho.consider(head, body)
            if (decision.line != null) return decision
            if (decision.waitForName) waiting = true
        }
        return NaverAlightEcho.Decision(waitForName = waiting)
    }

    private fun armNameWait() {
        if (nameWait != null) return
        val gen = generation
        val run = Runnable {
            nameWait = null
            if (gen != generation) return@Runnable
            val line = NaverAlightEcho.flushPendingSoon() ?: return@Runnable
            schedule(line)
        }
        nameWait = run
        main.postDelayed(run, NaverAlightEcho.NAME_WAIT_MS)
        log.emit("soon_wait_name")
    }

    private fun cancelNameWait() {
        nameWait?.let { main.removeCallbacks(it) }
        nameWait = null
    }

    private fun schedule(line: String) {
        val gen = generation
        lateinit var run: Runnable
        run = Runnable {
            pending.remove(run)
            if (gen != generation) return@Runnable
            log.emit("speak text=$line")
            NavigationEventVoice.playNaverEcho(line)
        }
        pending.add(run)
        log.emit("speak_scheduled delayMs=${NaverAlightEcho.AFTER_NAVER_MS} text=$line")
        main.postDelayed(run, NaverAlightEcho.AFTER_NAVER_MS)
    }
}
