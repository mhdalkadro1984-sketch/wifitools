package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(name = "nettools_prefs")

class NetworkRepository(
    private val context: Context,
    private val database: AppDatabase
) {
    private val themeKey = stringPreferencesKey("theme_mode")
    private val completedGuidesKey = stringSetPreferencesKey("completed_router_guides")
    private val trustedDeviceIpsKey = stringSetPreferencesKey("trusted_device_ips")

    val speedHistory: Flow<List<SpeedTestRecord>> = database.speedTestDao().observeHistory()
    val deviceAliases: Flow<List<DeviceAliasEntity>> = database.deviceAliasDao().observeAliases()
    val savedRouters: Flow<List<SavedRouterEntity>> = database.savedRouterDao().observeSavedRouters()
    val trustedDeviceIps: Flow<Set<String>> = context.appDataStore.data.map { prefs ->
        prefs[trustedDeviceIpsKey] ?: emptySet()
    }

    val themeMode: Flow<AppThemeMode> = context.appDataStore.data.map { prefs ->
        val raw = prefs[themeKey] ?: AppThemeMode.DARK.name
        AppThemeMode.entries.firstOrNull { it.name == raw } ?: AppThemeMode.DARK
    }

    val completedGuideIds: Flow<Set<String>> = context.appDataStore.data.map { prefs ->
        prefs[completedGuidesKey] ?: emptySet()
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.appDataStore.edit { prefs ->
            prefs[themeKey] = mode.name
        }
    }

    suspend fun toggleGuideCompleted(guideKey: String) {
        context.appDataStore.edit { prefs ->
            val current = prefs[completedGuidesKey] ?: emptySet()
            prefs[completedGuidesKey] = if (guideKey in current) {
                current - guideKey
            } else {
                current + guideKey
            }
        }
    }

    suspend fun saveSpeedTest(record: SpeedTestRecord) {
        database.speedTestDao().insert(record)
    }

    suspend fun deleteSpeedTest(id: Long) {
        database.speedTestDao().deleteById(id)
    }

    suspend fun clearSpeedHistory() {
        database.speedTestDao().clearAll()
    }

    suspend fun setDeviceTrusted(ip: String, trusted: Boolean) {
        val cleanIp = ip.trim()
        if (cleanIp.isEmpty()) return
        context.appDataStore.edit { prefs ->
            val current = prefs[trustedDeviceIpsKey] ?: emptySet()
            prefs[trustedDeviceIpsKey] = if (trusted) current + cleanIp else current - cleanIp
        }
    }

    suspend fun saveDeviceAlias(ip: String, alias: String) {
        val clean = alias.trim()
        if (clean.isEmpty()) {
            database.deviceAliasDao().deleteAlias(ip)
        } else {
            database.deviceAliasDao().upsertAlias(DeviceAliasEntity(ip = ip, alias = clean))
        }
    }

    suspend fun saveRouterProfile(profile: SavedRouterEntity) {
        database.savedRouterDao().upsert(profile)
    }

    suspend fun deleteRouterProfile(id: Long) {
        database.savedRouterDao().deleteById(id)
    }
}
