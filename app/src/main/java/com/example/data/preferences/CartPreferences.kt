package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.DEFAULT_WAREHOUSE_MAP_ID
import com.example.data.model.StartZone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "bayroute_prefs")

data class CartUserSettings(
    val activeMapId: Long = DEFAULT_WAREHOUSE_MAP_ID,
    val continuousScanToCart: Boolean = true,
    val coldPriorityFirst: Boolean = true,
    val startZone: StartZone = StartZone.FRONT_REGISTERS,
    val highContrastDarkMode: Boolean? = null,
)

class CartPreferences(private val context: Context) {

    private object Keys {
        val ACTIVE_MAP_ID = longPreferencesKey("active_map_id")
        val CONTINUOUS_SCAN_TO_CART = booleanPreferencesKey("continuous_scan_to_cart")
        val COLD_PRIORITY_FIRST = booleanPreferencesKey("cold_priority_first")
        val START_ZONE = stringPreferencesKey("start_zone")
        val DARK_MODE_OVERRIDE = stringPreferencesKey("dark_mode_override")
    }

    val settingsFlow: Flow<CartUserSettings> = context.dataStore.data.map { prefs ->
        val zoneName = prefs[Keys.START_ZONE]
        val zone = StartZone.entries.firstOrNull { it.name == zoneName } ?: StartZone.FRONT_REGISTERS
        val darkOverride = when (prefs[Keys.DARK_MODE_OVERRIDE]) {
            "dark" -> true
            "light" -> false
            else -> null
        }
        CartUserSettings(
            activeMapId = prefs[Keys.ACTIVE_MAP_ID] ?: DEFAULT_WAREHOUSE_MAP_ID,
            continuousScanToCart = prefs[Keys.CONTINUOUS_SCAN_TO_CART] ?: true,
            coldPriorityFirst = prefs[Keys.COLD_PRIORITY_FIRST] ?: true,
            startZone = zone,
            highContrastDarkMode = darkOverride,
        )
    }

    suspend fun setActiveMapId(mapId: Long) {
        context.dataStore.edit { it[Keys.ACTIVE_MAP_ID] = mapId }
    }

    suspend fun setContinuousScanToCart(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CONTINUOUS_SCAN_TO_CART] = enabled }
    }

    suspend fun setColdPriorityFirst(enabled: Boolean) {
        context.dataStore.edit { it[Keys.COLD_PRIORITY_FIRST] = enabled }
    }

    suspend fun setStartZone(zone: StartZone) {
        context.dataStore.edit { it[Keys.START_ZONE] = zone.name }
    }

    suspend fun setDarkModeOverride(dark: Boolean?) {
        context.dataStore.edit {
            it[Keys.DARK_MODE_OVERRIDE] = when (dark) {
                true -> "dark"
                false -> "light"
                null -> "system"
            }
        }
    }
}
