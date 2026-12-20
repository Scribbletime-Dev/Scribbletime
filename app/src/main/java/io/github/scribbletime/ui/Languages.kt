package io.github.scribbletime.ui

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

/**
 * Languages the app ships. Keep in sync with res/values-xx folders and res/xml/locales_config.xml.
 * Names are written in their own language so people can always find theirs.
 */
data class AppLanguage(val tag: String, val name: String)

object Languages {
    val all = listOf(
        AppLanguage("en", "English"),
        AppLanguage("nl", "Nederlands"),
    )

    /** The app's own language tag, or null when it follows the phone. */
    fun current(): String? =
        AppCompatDelegate.getApplicationLocales().toLanguageTags().takeIf { it.isNotEmpty() }
            ?.substringBefore('-')

    /** Sets the app language; null follows the phone. The activity restarts in the new language. */
    fun set(tag: String?) {
        AppCompatDelegate.setApplicationLocales(
            if (tag == null) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag),
        )
    }

    /** Best guess for the first-run picker: the phone's language if we have it, else English. */
    fun suggested(): String {
        val phone = LocaleListCompat.getAdjustedDefault()[0]?.language
        return all.firstOrNull { it.tag == phone }?.tag ?: "en"
    }
}
