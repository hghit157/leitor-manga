package com.multifontes.leitor.data.settings

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/** Modo de tema do app. */
enum class ThemeMode { SYSTEM, DARK, LIGHT }

/** Cor de destaque do app. */
enum class Accent { VIOLET, PINK, TEAL, AMBER }

/** Idioma da interface. */
enum class AppLanguage { PT, EN }

/** Layout do leitor de mangá/manhwa. */
enum class ReadingLayout { VERTICAL, PAGED }

/** Direção de leitura (ordem das páginas no modo paginado). */
enum class ReadingDirection { LTR, RTL }

/** Estado completo das configurações, observável pela UI. */
data class Settings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accent: Accent = Accent.VIOLET,
    val language: AppLanguage = AppLanguage.PT,
    val readingLayout: ReadingLayout = ReadingLayout.VERTICAL,
    val readingDirection: ReadingDirection = ReadingDirection.LTR,
    val keepScreenOn: Boolean = false,
    /** Fundo totalmente preto no tema escuro (1.3.4, ideia do Komikku). */
    val pureBlack: Boolean = false,
)

/**
 * Configurações do app persistidas em SharedPreferences e expostas como
 * StateFlow observável. Uma única instância por processo (criada na
 * MainActivity e passada para NavGraph/ReaderScreen).
 *
 * Kotlin puro + SharedPreferences: sem dependência de Room ou Compose.
 */
class SettingsStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readAll())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    // Atalhos de leitura (o valor atual do StateFlow).
    val themeMode: ThemeMode get() = _settings.value.themeMode
    val accent: Accent get() = _settings.value.accent
    val language: AppLanguage get() = _settings.value.language
    val readingLayout: ReadingLayout get() = _settings.value.readingLayout
    val readingDirection: ReadingDirection get() = _settings.value.readingDirection
    val keepScreenOn: Boolean get() = _settings.value.keepScreenOn
    val pureBlack: Boolean get() = _settings.value.pureBlack

    private fun readAll(): Settings = Settings(
        themeMode = enumPref(KEY_THEME_MODE, ThemeMode.SYSTEM),
        accent = enumPref(KEY_ACCENT, Accent.VIOLET),
        language = enumPref(KEY_LANGUAGE, AppLanguage.PT),
        readingLayout = enumPref(KEY_READING_LAYOUT, ReadingLayout.VERTICAL),
        readingDirection = enumPref(KEY_READING_DIRECTION, ReadingDirection.LTR),
        keepScreenOn = prefs.getBoolean(KEY_KEEP_SCREEN_ON, false),
        pureBlack = prefs.getBoolean(KEY_PURE_BLACK, false),
    )

    private inline fun <reified T : Enum<T>> enumPref(key: String, default: T): T {
        val name = prefs.getString(key, default.name) ?: default.name
        return runCatching { enumValueOf<T>(name) }.getOrDefault(default)
    }

    private fun update(block: SharedPreferences.Editor.() -> Unit) {
        prefs.edit().apply(block).apply()
        _settings.value = readAll()
    }

    fun setThemeMode(mode: ThemeMode) =
        update { putString(KEY_THEME_MODE, mode.name) }

    fun setAccent(accent: Accent) =
        update { putString(KEY_ACCENT, accent.name) }

    fun setLanguage(language: AppLanguage) =
        update { putString(KEY_LANGUAGE, language.name) }

    fun setReadingLayout(layout: ReadingLayout) =
        update { putString(KEY_READING_LAYOUT, layout.name) }

    fun setReadingDirection(direction: ReadingDirection) =
        update { putString(KEY_READING_DIRECTION, direction.name) }

    fun setKeepScreenOn(enabled: Boolean) =
        update { putBoolean(KEY_KEEP_SCREEN_ON, enabled) }

    fun setPureBlack(enabled: Boolean) =
        update { putBoolean(KEY_PURE_BLACK, enabled) }

    /** Mapa das configurações atuais, para incluir no backup JSON. */
    fun toMap(): Map<String, String> {
        val s = _settings.value
        return mapOf(
            "themeMode" to s.themeMode.name,
            "accent" to s.accent.name,
            "language" to s.language.name,
            "readingLayout" to s.readingLayout.name,
            "readingDirection" to s.readingDirection.name,
            "keepScreenOn" to s.keepScreenOn.toString(),
            "pureBlack" to s.pureBlack.toString(),
        )
    }

    /**
     * Contexto com o locale do idioma escolhido. Usado no attachBaseContext
     * da MainActivity: o idioma passa a valer após reiniciar o app.
     */
    fun localeContext(context: Context): Context {
        val locale = when (language) {
            AppLanguage.PT -> Locale("pt")
            AppLanguage.EN -> Locale.ENGLISH
        }
        Locale.setDefault(locale)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        return context.createConfigurationContext(config)
    }

    companion object {
        const val PREFS_NAME = "leitor_settings"

        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_ACCENT = "accent"
        const val KEY_LANGUAGE = "language"
        const val KEY_READING_LAYOUT = "reading_layout"
        const val KEY_READING_DIRECTION = "reading_direction"
        const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
        const val KEY_PURE_BLACK = "pure_black"
    }
}
