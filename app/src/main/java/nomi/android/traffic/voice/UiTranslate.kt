package nomi.android.traffic.voice

import android.app.Activity
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import nomi.traffic.R

/** Translates visible English copy after the language pack is ready. */
object UiTranslate {

    fun apply(activity: Activity) {
        if (VoiceLang.korean(activity)) return
        if (VoiceLang.translateTarget(activity) == null) return
        if (!LangPack.isModelReady(activity, VoiceLang.systemLanguage())) return
        apply(activity, activity.window.decorView)
    }

    fun apply(context: android.content.Context, root: View) {
        walk(context, root)
    }

    private fun walk(context: android.content.Context, view: View) {
        if (view is TextView) {
            if (view.id != R.id.routeCardDestination) {
                val text = view.text?.toString().orEmpty()
                if (text.isNotBlank() && !keep(text)) {
                    view.text = LangPack.uiText(context, text)
                }
                val desc = view.contentDescription?.toString().orEmpty()
                if (desc.isNotBlank() && !keep(desc)) {
                    view.contentDescription = LangPack.uiText(context, desc)
                }
            }
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) walk(context, view.getChildAt(i))
        }
    }

    private fun keep(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.length <= 2 && trimmed.all { it.isDigit() }) return true
        return trimmed == "Naver" || trimmed == "Google" || trimmed == "English"
    }
}
