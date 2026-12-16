package com.laxmikantsah.arrowescape.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.IOException

private const val SETTINGS_STORE_NAME = "arrow_escape_settings"

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = SETTINGS_STORE_NAME,
    produceMigrations = { context ->
        listOf(SharedPreferencesMigration(context, SETTINGS_STORE_NAME))
    }
)

/**
 * Available visual themes in Arrow Escape.
 */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    AMOLED
}

/**
 * Persistent user settings state.
 */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
    val strictModeDefault: Boolean = false,
    val timedModeDefault: Boolean = false,
    val colorblindSafe: Boolean = false,
    val allowUndoInMaster: Boolean = false
)

/**
 * App-private Jetpack DataStore persistence for user preferences and accessibility toggles.
 */
class SettingsRepository(context: Context) {

    private val dataStore: DataStore<Preferences> = context.applicationContext.settingsDataStore
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _settings = MutableStateFlow(AppSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    @Volatile
    private var localMutationOccurred = false

    init {
        ioScope.launch {
            val prefs = dataStore.data
                .catch { exception ->
                    if (exception is IOException) {
                        emit(emptyPreferences())
                    } else {
                        throw exception
                    }
                }
                .first()
            if (!localMutationOccurred) {
                val raw = prefs[KEY_SETTINGS_JSON]
                if (raw != null) {
                    _settings.value = runCatching { deserialize(raw) }.getOrDefault(AppSettings())
                }
            }
            _isLoaded.value = true
        }
    }

    fun setThemeMode(mode: ThemeMode) = update { it.copy(themeMode = mode) }
    fun setSoundEnabled(enabled: Boolean) = update { it.copy(soundEnabled = enabled) }
    fun setHapticsEnabled(enabled: Boolean) = update { it.copy(hapticsEnabled = enabled) }
    fun setReduceMotion(enabled: Boolean) = update { it.copy(reduceMotion = enabled) }
    fun setStrictModeDefault(enabled: Boolean) = update { it.copy(strictModeDefault = enabled) }
    fun setTimedModeDefault(enabled: Boolean) = update { it.copy(timedModeDefault = enabled) }
    fun setColorblindSafe(enabled: Boolean) = update { it.copy(colorblindSafe = enabled) }
    fun setAllowUndoInMaster(enabled: Boolean) = update { it.copy(allowUndoInMaster = enabled) }

    private inline fun update(transform: (AppSettings) -> AppSettings) {
        localMutationOccurred = true
        val next = transform(_settings.value)
        _settings.value = next
        val serialized = serialize(next)
        ioScope.launch {
            dataStore.edit { prefs ->
                prefs[KEY_SETTINGS_JSON] = serialized
            }
        }
    }

    private fun serialize(settings: AppSettings): String {
        return JSONObject().apply {
            put("themeMode", settings.themeMode.name)
            put("soundEnabled", settings.soundEnabled)
            put("hapticsEnabled", settings.hapticsEnabled)
            put("reduceMotion", settings.reduceMotion)
            put("strictModeDefault", settings.strictModeDefault)
            put("timedModeDefault", settings.timedModeDefault)
            put("colorblindSafe", settings.colorblindSafe)
            put("allowUndoInMaster", settings.allowUndoInMaster)
        }.toString()
    }

    private fun deserialize(raw: String): AppSettings {
        val json = JSONObject(raw)
        val themeName = json.optString("themeMode", ThemeMode.SYSTEM.name)
        val themeMode = ThemeMode.entries.firstOrNull { it.name == themeName } ?: ThemeMode.SYSTEM
        return AppSettings(
            themeMode = themeMode,
            soundEnabled = json.optBoolean("soundEnabled", true),
            hapticsEnabled = json.optBoolean("hapticsEnabled", true),
            reduceMotion = json.optBoolean("reduceMotion", false),
            strictModeDefault = json.optBoolean("strictModeDefault", false),
            timedModeDefault = json.optBoolean("timedModeDefault", false),
            colorblindSafe = json.optBoolean("colorblindSafe", false),
            allowUndoInMaster = json.optBoolean("allowUndoInMaster", false)
        )
    }

    companion object {
        private val KEY_SETTINGS_JSON = stringPreferencesKey("settings_json")
    }
}
