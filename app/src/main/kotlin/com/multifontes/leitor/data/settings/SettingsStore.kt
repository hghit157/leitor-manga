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
    /** Só baixar capítulos em Wi-Fi (1.3.5). */
    val wifiOnlyDownloads: Boolean = false,
    /** Atualizar capas e descrições automaticamente (1.3.5). */
    val autoUpdateMetadata: Boolean = true,
    /** Buscar capítulos ao adicionar uma obra aos favoritos (1.3.5). */
    val fetchDetailsOnFavorite: Boolean = true,
    /** Último backup criado ou restaurado, em ms desde a época Unix; 0 = nunca. */
    val lastBackupAtMillis: Long = 0L,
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
    val wifiOnlyDownloads: Boolean get() = _settings.value.wifiOnlyDownloads
    val autoUpdateMetadata: Boolean get() = _settings.value.autoUpdateMetadata
    val fetchDetailsOnFavorite: Boolean get() = _settings.value.fetchDetailsOnFavorite
    val lastBackupAtMillis: Long get() = _settings.value.lastBackupAtMillis

    private fun readAll(): Settings = Settings(
        themeMode = enumPref(KEY_THEME_MODE, ThemeMode.SYSTEM),
        accent = enumPref(KEY_ACCENT, Accent.VIOLET),
        language = enumPref(KEY_LANGUAGE, AppLanguage.PT),
        readingLayout = enumPref(KEY_READING_LAYOUT, ReadingLayout.VERTICAL),
        readingDirection = enumPref(KEY_READING_DIRECTION, ReadingDirection.LTR),
        keepScreenOn = prefs.getBoolean(KEY_KEEP_SCREEN_ON, false),
        pureBlack = prefs.getBoolean(KEY_PURE_BLACK, false),
        wifiOnlyDownloads = prefs.getBoolean(KEY_WIFI_ONLY_DOWNLOADS, false),
        autoUpdateMetadata = prefs.getBoolean(KEY_AUTO_UPDATE_METADATA, true),
        fetchDetailsOnFavorite = prefs.getBoolean(KEY_FETCH_DETAILS_ON_FAVORITE, true),
        lastBackupAtMillis = prefs.getLong(KEY_LAST_BACKUP_AT_MILLIS, 0L),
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

    fun setWifiOnlyDownloads(enabled: Boolean) =
        update { putBoolean(KEY_WIFI_ONLY_DOWNLOADS, enabled) }

    fun setAutoUpdateMetadata(enabled: Boolean) =
        update { putBoolean(KEY_AUTO_UPDATE_METADATA, enabled) }

    fun setFetchDetailsOnFavorite(enabled: Boolean) =
        update { putBoolean(KEY_FETCH_DETAILS_ON_FAVORITE, enabled) }

    fun setLastBackupAtMillis(millis: Long) =
        update { putLong(KEY_LAST_BACKUP_AT_MILLIS, millis) }

    /** Marca agora como o momento do último backup (criado ou restaurado). */
    fun markBackupDone() = setLastBackupAtMillis(System.currentTimeMillis())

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
            "wifiOnlyDownloads" to s.wifiOnlyDownloads.toString(),
            "autoUpdateMetadata" to s.autoUpdateMetadata.toString(),
            "fetchDetailsOnFavorite" to s.fetchDetailsOnFavorite.toString(),
            "lastBackupAtMillis" to s.lastBackupAtMillis.toString(),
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
        const val KEY_WIFI_ONLY_DOWNLOADS = "wifi_only_downloads"
        const val KEY_AUTO_UPDATE_METADATA = "auto_update_metadata"
        const val KEY_FETCH_DETAILS_ON_FAVORITE = "fetch_details_on_favorite"
        const val KEY_LAST_BACKUP_AT_MILLIS = "last_backup_at_millis"
    }
}
