package nomi.android.traffic.voice

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/** Wraps an activity so Korean phones keep Korean copy and everyone else starts from English. */
object AppLanguage {

    fun wrap(base: Context): Context {
        VoiceLang.attach(base)
        val locale = if (VoiceLang.korean(base)) Locale.KOREAN else Locale.ENGLISH
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }
}
