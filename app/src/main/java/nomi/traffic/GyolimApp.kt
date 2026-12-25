package nomi.traffic

import android.app.Application
import nomi.android.traffic.AccessibilityOffAlert
import nomi.android.traffic.FieldLogs
import nomi.android.traffic.NavigationEventVoice
import nomi.android.traffic.voice.LangPack
import nomi.android.traffic.voice.VoiceLang

class GyolimApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val dir = filesDir
        Thread({ FieldLogs.purgeIfRelease(dir) }, "field-logs-purge").start()
        VoiceLang.attach(this)
        LangPack.attach(this)
        NavigationEventVoice.prepare(this)
        AccessibilityOffAlert.cancelLeftoverNotice(this)
    }
}
