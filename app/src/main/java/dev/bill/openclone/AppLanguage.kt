package dev.bill.openclone

import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.app.AppCompatActivity
import androidx.core.os.LocaleListCompat
import java.util.Locale

/**
 * In-app language choice.
 *
 * [AppCompatDelegate.setApplicationLocales] is the store of record: AppCompat
 * persists it, recreates live activities when it changes, and on API 33+ syncs
 * it to the platform's per-app locale so system UI is translated too. The extra
 * key in [PREFS_NAME] only lets Settings render the current selection as a
 * dialog radio; it is not used to resolve strings.
 *
 * Every activity extends [Activity], which pins the chosen locale on the base
 * context so resource lookup, view inflation, dialogs, and string formatting
 * all agree even when the delegate and the platform disagree mid-frame.
 */
object AppLanguage {

    private const val PREFS_NAME = "openclone_settings"
    private const val KEY_LANGUAGE = "language"

    /** Empty tag = follow the system locale (no override). */
    const val SYSTEM = ""
    const val ENGLISH = "en"
    const val INDONESIAN = "in"

    /** Languages offered in Settings, in display order. */
    val supported: List<String> = listOf(ENGLISH, INDONESIAN)

    /** Last explicit pick, or [SYSTEM] when the app follows the device. */
    fun current(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE, SYSTEM)
            ?: SYSTEM

    /**
     * Persists and applies a tag. AppCompat handles recreation, so callers must
     * not [android.app.Activity.recreate] themselves.
     */
    fun setLanguage(context: Context, tag: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, tag)
            .apply()
        // Older Android versions are not split APKs per language: both catalogs
        // ship in the base, so there is nothing to download at runtime.
        @Suppress("AppBundleLocaleChanges")
        AppCompatDelegate.setApplicationLocales(
            if (tag.isEmpty()) {
                LocaleListCompat.getEmptyLocaleList()
            } else {
                LocaleListCompat.forLanguageTags(tag)
            },
        )
    }

    /**
     * Display name of [tag] in the language currently bound to the context.
     * Component naming (`AppLanguage.labelResFor`) keeps it visible from Kotlin.
     */
    @JvmStatic
    fun labelResFor(tag: String): Int = when (tag) {
        ENGLISH -> R.string.settings_language_en
        INDONESIAN -> R.string.settings_language_in
        else -> R.string.settings_language_system
    }

    /**
     * Base activity carrying the language override into every screen.
     * Settings persists the choice through [setLanguage]; nothing else needs
     * to touch the locale.
     */
    abstract class Activity : AppCompatActivity() {

        override fun attachBaseContext(newBase: Context) {
            super.attachBaseContext(withLanguage(newBase))
        }

        /**
         * A tag to pin, from the delegate first and the stored pick second:
         * on API 33+ the platform may already hold the locale in the resource
         * config before the delegate is initialised.
         */
        private fun withLanguage(base: Context): Context {
            val tag = AppCompatDelegate.getApplicationLocales().toLanguageTags()
                .ifEmpty { current(base) }
            if (tag.isEmpty()) return base
            val config = Configuration(base.resources.configuration)
            config.setLocale(Locale.forLanguageTag(tag))
            return base.createConfigurationContext(config)
        }
    }
}
