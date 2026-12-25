package nomi.android.traffic.voice

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * Downloads the ML Kit language pack for the phone language and translates
 * English guidance on the device.
 */
object LangPack {

    private const val PREFS = "lang_pack"
    private const val KEY_FALLBACK = "english_fallback"
    private const val KEY_READY = "ready_lang"
    private const val TRANSLATE_WAIT_MS = 2_500L
    private const val VOICE_WAIT_MS = 8_000L

    @Volatile
    private var translator: Translator? = null

    @Volatile
    private var translatorLang: String? = null

    @Volatile
    private var voiceCache: Pair<String, Boolean>? = null

    private val probeLock = Any()
    private var probeRunning = false
    private var probeGen = 0
    private val probeCallbacks = mutableListOf<(Boolean) -> Unit>()

    fun attach(context: Context) {
        VoiceLang.attach(context)
    }

    fun usesEnglishFallback(context: Context): Boolean =
        prefs(context).getBoolean(KEY_FALLBACK, false)

    fun chooseEnglish(context: Context) {
        prefs(context).edit().putBoolean(KEY_FALLBACK, true).apply()
        closeTranslator()
    }

    fun markReady(context: Context, language: String) {
        prefs(context).edit()
            .putBoolean(KEY_FALLBACK, false)
            .putString(KEY_READY, language)
            .apply()
        voiceCache = null
    }

    fun forgetVoice() {
        synchronized(probeLock) {
            probeGen += 1
            voiceCache = null
        }
    }

    fun needsVoiceProbe(context: Context): Boolean {
        VoiceLang.attach(context)
        if (VoiceLang.mode(context) != VoiceLang.Mode.SYSTEM) return false
        val target = VoiceLang.systemLanguage()
        if (!MlKitLangs.needsPack(target)) return false
        if (usesEnglishFallback(context)) return false
        if (!isModelReady(context, target)) return false
        return voiceCache?.first != target
    }

    fun refreshVoice(context: Context, onDone: (() -> Unit)? = null) {
        val target = VoiceLang.systemLanguage()
        val cached = voiceCache
        if (cached != null && cached.first == target) {
            onDone?.invoke()
            return
        }
        val app = context.applicationContext
        val gen: Int
        synchronized(probeLock) {
            if (onDone != null) probeCallbacks += { onDone() }
            if (probeRunning) return
            probeRunning = true
            gen = probeGen
        }
        Thread({
            val checked = checkVoice(app, target) ?: false
            val callbacks: List<(Boolean) -> Unit>
            synchronized(probeLock) {
                if (gen == probeGen) voiceCache = target to checked
                probeRunning = false
                callbacks = probeCallbacks.toList()
                probeCallbacks.clear()
            }
            Handler(Looper.getMainLooper()).post {
                callbacks.forEach { it(checked) }
            }
        }, "nomi-tts-probe").start()
    }

    fun shouldAsk(context: Context): Boolean {
        VoiceLang.attach(context)
        if (VoiceLang.mode(context) != VoiceLang.Mode.SYSTEM) return false
        val target = VoiceLang.systemLanguage()
        if (!MlKitLangs.needsPack(target)) return false
        if (usesEnglishFallback(context)) return false
        if (!isModelReady(context, target)) return true
        return !voiceAvailable(context, target)
    }

    fun needsDownload(context: Context): Boolean {
        val target = VoiceLang.systemLanguage()
        return MlKitLangs.needsPack(target) && !isModelReady(context, target)
    }

    fun needsVoice(context: Context): Boolean {
        val target = VoiceLang.systemLanguage()
        return MlKitLangs.needsPack(target) && isModelReady(context, target) && !voiceAvailable(context, target)
    }

    fun readyToSpeak(context: Context, language: String): Boolean =
        isModelReady(context, language) && voiceAvailable(context, language)

    fun isModelReady(context: Context, language: String): Boolean {
        if (prefs(context).getString(KEY_READY, null) == language) return true
        val modelLang = TranslateLanguage.fromLanguageTag(language) ?: return false
        return try {
            val model = TranslateRemoteModel.Builder(modelLang).build()
            Tasks.await(RemoteModelManager.getInstance().isModelDownloaded(model), 2, TimeUnit.SECONDS)
        } catch (_: Exception) {
            false
        }
    }

    fun download(context: Context, language: String, onDone: (Boolean) -> Unit) {
        val modelLang = TranslateLanguage.fromLanguageTag(language)
        if (modelLang == null) {
            onDone(false)
            return
        }
        val translator = translatorFor(language) ?: run {
            onDone(false)
            return
        }
        translator.downloadModelIfNeeded(DownloadConditions.Builder().build())
            .addOnSuccessListener {
                markReady(context, language)
                onDone(true)
            }
            .addOnFailureListener {
                onDone(false)
            }
    }

    fun translateOrEnglish(context: Context, english: String): String {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            val holder = arrayOf(english)
            val done = CountDownLatch(1)
            Thread({
                holder[0] = translateBlocking(context, english)
                done.countDown()
            }, "nomi-translate").start()
            return try {
                if (done.await(TRANSLATE_WAIT_MS + 1_000L, TimeUnit.MILLISECONDS)) holder[0] else english
            } catch (_: Exception) {
                english
            }
        }
        return translateBlocking(context, english)
    }

    private fun translateBlocking(context: Context, english: String): String {
        val target = VoiceLang.translateTarget(context) ?: return english
        if (!isModelReady(context, target)) return english
        val translator = translatorFor(target) ?: return english
        val (guarded, held) = NameGuard.protect(english)
        return try {
            val translated = Tasks.await(translator.translate(guarded), TRANSLATE_WAIT_MS, TimeUnit.MILLISECONDS)
            NameGuard.restore(translated, held) ?: english
        } catch (_: Exception) {
            english
        }
    }

    fun uiText(context: Context, english: String): String {
        if (english.isBlank()) return english
        if (VoiceLang.korean(context)) return english
        if (VoiceLang.translateTarget(context) == null) return english
        return translateOrEnglish(context, english)
    }

    fun voiceAvailable(context: Context, language: String): Boolean {
        voiceCache?.let { if (it.first == language) return it.second }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            refreshVoice(context)
            return false
        }
        val checked = checkVoice(context.applicationContext, language) ?: return false
        voiceCache = language to checked
        return checked
    }

    /**
     * Google TTS delivers onInit on the main looper. Waiting for that callback
     * on the main thread times out even when the voice is already installed.
     */
    private fun checkVoice(context: Context, language: String): Boolean? {
        val locales = voiceLocales(language)
        val ready = CountDownLatch(1)
        val best = AtomicInteger(TextToSpeech.LANG_NOT_SUPPORTED)
        val holder = arrayOfNulls<TextToSpeech>(1)
        val main = Handler(Looper.getMainLooper())
        main.post {
            try {
                lateinit var engine: TextToSpeech
                engine = TextToSpeech(context) { status ->
                    if (status == TextToSpeech.SUCCESS) {
                        var found = TextToSpeech.LANG_NOT_SUPPORTED
                        for (locale in locales) {
                            val value = try {
                                engine.isLanguageAvailable(locale)
                            } catch (_: Exception) {
                                TextToSpeech.LANG_NOT_SUPPORTED
                            }
                            if (value > found) found = value
                        }
                        best.set(found)
                    }
                    ready.countDown()
                }
                holder[0] = engine
            } catch (_: Exception) {
                ready.countDown()
            }
        }
        return try {
            val completed = ready.await(VOICE_WAIT_MS, TimeUnit.MILLISECONDS)
            if (!completed) null else best.get() >= TextToSpeech.LANG_AVAILABLE
        } catch (_: Exception) {
            null
        } finally {
            main.post {
                try {
                    holder[0]?.shutdown()
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun voiceLocales(language: String): List<Locale> {
        val code = MlKitLangs.normalize(language)
        val locales = linkedSetOf(
            Locale.forLanguageTag(code),
            Locale.Builder().setLanguage(code).build(),
        )
        if (code == "fr") locales += Locale.FRANCE
        if (code == "en") locales += Locale.US
        return locales.toList()
    }

    private fun translatorFor(language: String): Translator? {
        val current = translator
        if (current != null && translatorLang == language) return current
        closeTranslator()
        val target = TranslateLanguage.fromLanguageTag(language) ?: return null
        val created = Translation.getClient(
            TranslatorOptions.Builder()
                .setSourceLanguage(TranslateLanguage.ENGLISH)
                .setTargetLanguage(target)
                .build(),
        )
        translator = created
        translatorLang = language
        return created
    }

    private fun closeTranslator() {
        try {
            translator?.close()
        } catch (_: Exception) {
        }
        translator = null
        translatorLang = null
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
