package org.metevka.releases

import android.annotation.SuppressLint
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Единственная настройка приложения — язык интерфейса: "en" или "ru".
 * Пустая строка означает «язык ещё не выбран»: на первом запуске показывается меню выбора,
 * а до выбора интерфейс работает на английском (язык по умолчанию).
 * Выбор сохраняется синхронно, поэтому меню не появится повторно.
 */
class SettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _language = MutableStateFlow(prefs.getString(KEY_LANGUAGE, "").orEmpty())
    val language: StateFlow<String> = _language.asStateFlow()

    /** "" — язык ещё не выбран; иначе "en" или "ru". */
    val languageCode: String get() = _language.value

    /** Язык для уже отрисованного интерфейса: до выбора — английский. */
    val uiLanguage: String get() = if (_language.value == "ru") "ru" else "en"

    @SuppressLint("ApplySharedPref")
    fun setLanguage(code: String) {
        val next = if (code == "ru") "ru" else "en"
        if (_language.value == next) return
        // commit(), а не apply(): выбор языка должен пережить даже мгновенное закрытие приложения.
        prefs.edit().putString(KEY_LANGUAGE, next).commit()
        _language.value = next
    }

    private companion object {
        const val PREFS_NAME = "app_settings_v1"
        const val KEY_LANGUAGE = "language"
    }
}
