package io.appfactory.cratepin.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.IOException

private val Context.cratePinPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cratepin_prefs",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

enum class ThemePreference {
    SYSTEM,
    LIGHT,
    DARK,
    ;

    companion object {
        fun fromStored(value: String?): ThemePreference =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: SYSTEM
    }
}

data class UserPreferences(
    val theme: ThemePreference = ThemePreference.SYSTEM,
    val dynamicColor: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val defaultBreakerVoltage: Int = 120,
    val defaultBinCategory: String = "General",
    val lastSyncedAtMs: Long = 0L,
    val lastSyncSummary: String = "",
    val lastBackupAtMs: Long = 0L,
    val pinnedWidgetPanelId: String = "",
)

class UserPreferencesRepository(private val dataStore: DataStore<Preferences>) {
    constructor(context: Context) : this(context.applicationContext.cratePinPrefsDataStore)

    val preferences: Flow<UserPreferences> =
        dataStore.data
            .catch { err ->
                if (err is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw err
                }
            }
            .map { prefs ->
                UserPreferences(
                    theme = ThemePreference.fromStored(prefs[KEY_THEME]),
                    dynamicColor = prefs[KEY_DYNAMIC_COLOR] ?: false,
                    hapticsEnabled = prefs[KEY_HAPTICS_ENABLED] ?: true,
                    defaultBreakerVoltage = prefs[KEY_DEFAULT_BREAKER_VOLTAGE] ?: 120,
                    defaultBinCategory = prefs[KEY_DEFAULT_BIN_CATEGORY] ?: "General",
                    lastSyncedAtMs = prefs[KEY_LAST_SYNCED_AT_MS] ?: 0L,
                    lastSyncSummary = prefs[KEY_LAST_SYNC_SUMMARY].orEmpty(),
                    lastBackupAtMs = prefs[KEY_LAST_BACKUP_AT_MS] ?: 0L,
                    pinnedWidgetPanelId = prefs[KEY_PINNED_WIDGET_PANEL_ID].orEmpty(),
                )
            }

    suspend fun setTheme(theme: ThemePreference) {
        withContext(Dispatchers.IO) {
            dataStore.edit { it[KEY_THEME] = theme.name }
        }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { it[KEY_DYNAMIC_COLOR] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_HAPTICS_ENABLED] = enabled }
    }

    suspend fun setDefaultBreakerVoltage(voltage: Int) {
        val safeVoltage = if (voltage == 230) 230 else 120
        dataStore.edit { it[KEY_DEFAULT_BREAKER_VOLTAGE] = safeVoltage }
    }

    suspend fun setDefaultBinCategory(category: String) {
        val clean = category.trim().ifBlank { "General" }.take(40)
        dataStore.edit { it[KEY_DEFAULT_BIN_CATEGORY] = clean }
    }

    suspend fun recordSync(syncedAtMs: Long, summary: String) {
        dataStore.edit { prefs ->
            prefs[KEY_LAST_SYNCED_AT_MS] = syncedAtMs
            prefs[KEY_LAST_SYNC_SUMMARY] = summary
        }
    }

    suspend fun clearSyncMetadata() {
        dataStore.edit { prefs ->
            prefs[KEY_LAST_SYNCED_AT_MS] = 0L
            prefs[KEY_LAST_SYNC_SUMMARY] = ""
        }
    }

    suspend fun recordBackup(backupAtMs: Long) {
        dataStore.edit { it[KEY_LAST_BACKUP_AT_MS] = backupAtMs }
    }

    suspend fun setPinnedWidgetPanelId(panelId: String) {
        dataStore.edit { it[KEY_PINNED_WIDGET_PANEL_ID] = panelId }
    }

    private companion object {
        val KEY_THEME = stringPreferencesKey("theme_preference")
        val KEY_DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val KEY_HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val KEY_DEFAULT_BREAKER_VOLTAGE = intPreferencesKey("default_breaker_voltage")
        val KEY_DEFAULT_BIN_CATEGORY = stringPreferencesKey("default_bin_category")
        val KEY_LAST_SYNCED_AT_MS = longPreferencesKey("last_synced_at_ms")
        val KEY_LAST_SYNC_SUMMARY = stringPreferencesKey("last_sync_summary")
        val KEY_LAST_BACKUP_AT_MS = longPreferencesKey("last_backup_at_ms")
        val KEY_PINNED_WIDGET_PANEL_ID = stringPreferencesKey("pinned_widget_panel_id")
    }
}
