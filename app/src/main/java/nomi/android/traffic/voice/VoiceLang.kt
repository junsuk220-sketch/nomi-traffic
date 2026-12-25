package nomi.android.traffic.voice

import android.content.Context
import java.util.Locale

/**
 * Voice language for spoken lines and TTS. Default follows the phone language;
 * the home screen can pin Korean or English.
 *
 * Prefs are loaded into [cached] whenever [attach] or [setMode] runs, so speech
 * cells can call [english] without a Context.
 */
object VoiceLang {

    enum class Mode {
        SYSTEM,
        KOREAN,
        ENGLISH,
    }

    private const val PREFS = "setup"
    private const val KEY = "voice_lang"

    @Volatile
    private var forced: Mode? = null

    @Volatile
    private var cached: Mode = Mode.SYSTEM

    @Volatile
    private var app: Context? = null

    /** Load prefs into memory. Call from Activity / service prepare. */
    fun attach(context: Context) {
        app = context.applicationContext
        if (forced == null) cached = readPrefs(context.applicationContext)
    }

    fun mode(context: Context? = null): Mode {
        forced?.let { return it }
        val ctx = context?.applicationContext ?: app
        if (ctx != null) {
            cached = readPrefs(ctx)
        }
        return cached
    }

    fun setMode(context: Context, mode: Mode) {
        val appCtx = context.applicationContext
        app = appCtx
        appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, mode.name)
            .apply()
        forced = null
        cached = mode
    }

    /** True when spoken lines and TTS should be English. */
    fun english(context: Context? = null): Boolean = when (mode(context)) {
        Mode.KOREAN -> false
        Mode.ENGLISH -> true
        Mode.SYSTEM -> Locale.getDefault().language.startsWith("en", ignoreCase = true)
    }

    fun ttsLocale(context: Context? = null): Locale =
        if (english(context)) Locale.ENGLISH else Locale.KOREAN

    /** Unit tests keep Korean expectations. */
    fun forceForTest(mode: Mode?) {
        forced = mode
        if (mode != null) cached = mode
    }

    internal fun resetForTest() {
        forced = Mode.KOREAN
        cached = Mode.KOREAN
        app = null
    }

    private fun readPrefs(context: Context): Mode {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, Mode.SYSTEM.name)
            ?: Mode.SYSTEM.name
        return runCatching { Mode.valueOf(raw) }.getOrDefault(Mode.SYSTEM)
    }
}
