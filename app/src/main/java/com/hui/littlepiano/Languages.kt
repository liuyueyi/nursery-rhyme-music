package com.hui.littlepiano

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

internal const val LANGUAGE_KEY = "ui_language"

internal val languages = linkedMapOf(
    "zh-CN" to "简体中文",
    "zh-TW" to "繁體中文",
    "en" to "English",
    "ja" to "日本語",
    "ko" to "한국어",
    "fr" to "Français",
    "de" to "Deutsch",
    "es" to "Español",
    "system" to ""
)

internal fun uiLocale(code: String?, device: Locale): Locale {
    val choice = if (code == "system") device else Locale.forLanguageTag(code ?: "zh-CN")
    return when (choice.language) {
        "zh" -> if (choice.script == "Hant" || choice.script.isEmpty() && choice.country in listOf("HK","MO","TW")) Locale.TAIWAN else Locale.CHINA
        "ja" -> Locale.JAPAN
        "ko" -> Locale.KOREA
        "fr" -> Locale.FRANCE
        "de" -> Locale.GERMANY
        "es" -> Locale.forLanguageTag("es-ES")
        else -> Locale.ENGLISH
    }
}

internal fun Context.inAppLanguage(): Context {
    val code = getSharedPreferences("practice", Context.MODE_PRIVATE).getString(LANGUAGE_KEY,"zh-CN")
    val config = Configuration(resources.configuration)
    config.setLocale(uiLocale(code, config.locales[0]))
    return createConfigurationContext(config)
}

internal fun Context.local(key: String) = catalogName(key, resources.configuration.locales[0])
internal fun Context.titleOf(song: Song) = local(song.title)
internal fun Context.spoken(tone: Tone?) = when (tone) {
    null -> ""
    Tone.HIGH_DO -> getString(R.string.high_do)
    else -> "${tone.symbol} ${tone.syllable}"
}
