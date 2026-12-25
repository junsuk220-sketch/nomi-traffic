package nomi.android.traffic.api.google.seat

import nomi.android.traffic.NavigationEventVoice
import nomi.android.traffic.api.google.read.GoogleCellLog
import java.io.File

/** Host for GoogleSeat. */
object GoogleSeatShadow {

    private val log = GoogleCellLog("GOOGLE_SEAT", "nomi-google-seat.log")

    fun attach(filesDir: File) = log.attach(filesDir)

    fun onScreen(blobs: List<String>, live: Boolean) {
        val text = GoogleSeat.onScreen(blobs, live) ?: return
        log.emit("speak text=$text")
        NavigationEventVoice.playGoogle(text)
    }

    fun end() {
        GoogleSeat.reset()
        log.emit("reset trip_end")
    }
}
