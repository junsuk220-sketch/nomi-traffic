package nomi.android.traffic.api.bangmyeon

import android.util.Log
import nomi.android.traffic.FieldLogs
import java.io.File

/** Field-only logs for the 방면 confirm line. Does not change decisions. */
internal object NaverDirectionConfirmDebug {
    const val TAG = "NAVER_DIRECTION"
    private const val BUILD = "vc187-direction-confirm"
    private const val FILE_NAME = "nomi-direction.log"

    @Volatile
    private var dir: File? = null

    fun attach(filesDir: File) {
        if (!FieldLogs.enabled) return
        dir = filesDir
    }

    fun emit(message: String) {
        val line = "[NAVER_DIRECTION] $message build=$BUILD"
        try {
            Log.i(TAG, line)
        } catch (_: Throwable) {
        }
        val folder = dir ?: return
        try {
            File(folder, FILE_NAME).appendText("${System.currentTimeMillis()} $line\n")
        } catch (_: Throwable) {
        }
    }
}
