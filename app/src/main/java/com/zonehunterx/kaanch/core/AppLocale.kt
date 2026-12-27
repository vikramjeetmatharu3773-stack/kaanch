package com.zonehunterx.kaanch.core

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/** Applies the chosen app language (system, en, hi, pa) to resources and Android 13+ locale APIs. */
object AppLocale {
    private const val PREFS = "music_locale"
    private const val KEY = "tag"

    fun wrap(base: Context): Context {
        val tag = runCatching {
            base.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "system")
        }.getOrNull() ?: "system"
        if (tag == "system") return base
        return runCatching {
            val locale = Locale.forLanguageTag(tag)
            Locale.setDefault(locale)
            val config = Configuration(base.resources.configuration)
            config.setLocale(locale)
            config.setLayoutDirection(locale)
            base.createConfigurationContext(config)
        }.getOrDefault(base)
    }

    fun apply(context: Context, language: String) {
        val tag = language.ifBlank { "system" }
        runCatching {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, tag).apply()
        }
        if (Build.VERSION.SDK_INT >= 33) {
            runCatching {
                val manager = context.getSystemService(LocaleManager::class.java)
                manager?.applicationLocales = if (tag == "system") LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
            }
        }
    }
}
