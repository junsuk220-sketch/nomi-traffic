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

    fun systemLanguage(): String = MlKitLangs.normalize(Locale.getDefault().language)

    /** True when spoken lines and on-screen copy should stay Korean. */
    fun korean(context: Context? = null): Boolean = when (mode(context)) {
        Mode.KOREAN -> true
        Mode.ENGLISH -> false
        Mode.SYSTEM -> systemLanguage().startsWith("ko")
    }

    /**
     * True when spoken lines start from English templates.
     * Other system languages also start from English, then translate.
     */
    fun english(context: Context? = null): Boolean = !korean(context)

    /** Target language for on-device translation, or null when Korean or English is enough. */
    fun translateTarget(context: Context? = null): String? {
        if (korean(context)) return null
        if (mode(context) == Mode.ENGLISH) return null
        if (mode(context) == Mode.KOREAN) return null
        val code = systemLanguage()
        if (!MlKitLangs.needsPack(code)) return null
        val ctx = context?.applicationContext ?: app
        if (ctx != null && LangPack.usesEnglishFallback(ctx)) return null
        return code
    }

    fun ttsLocale(context: Context? = null): Locale {
        if (korean(context)) return Locale.KOREAN
        val target = translateTarget(context)
        val ctx = context?.applicationContext ?: app
        if (target != null && ctx != null && LangPack.readyToSpeak(ctx, target)) {
            return Locale.forLanguageTag(target)
        }
        return Locale.ENGLISH
    }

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
