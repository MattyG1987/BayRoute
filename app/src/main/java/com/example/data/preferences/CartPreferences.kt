package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.DEFAULT_WAREHOUSE_MAP_ID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "bayroute_prefs")

const val DEFAULT_ROUTE_FLOW_COLOR_HEX = "#E65100"
const val MIN_UI_SCALE = 0.85f
const val MAX_UI_SCALE = 1.35f

data class CartUserSettings(
    val activeMapId: Long = DEFAULT_WAREHOUSE_MAP_ID,
    val continuousScanToCart: Boolean = true,
    val coldPriorityFirst: Boolean = true,
    val selectedStartId: String = "",
    val highContrastDarkMode: Boolean? = null,
    val routeFlowColorHex: String = DEFAULT_ROUTE_FLOW_COLOR_HEX,
    val controlScale: Float = 1.0f,
    val menuScale: Float = 1.0f,
    val requireBluetoothApproval: Boolean = true,
    val includeFloorplanInBluetoothSync: Boolean = false,
)

class CartPreferences(private val context: Context) {

    private object Keys {
        val ACTIVE_MAP_ID = longPreferencesKey("active_map_id")
        val CONTINUOUS_SCAN_TO_CART = booleanPreferencesKey("continuous_scan_to_cart")
        val COLD_PRIORITY_FIRST = booleanPreferencesKey("cold_priority_first")
        val SELECTED_START_ID = stringPreferencesKey("selected_start_id")
        val DARK_MODE_OVERRIDE = stringPreferencesKey("dark_mode_override")
        val ROUTE_FLOW_COLOR_HEX = stringPreferencesKey("route_flow_color_hex")
        val CONTROL_SCALE = floatPreferencesKey("control_scale")
        val MENU_SCALE = floatPreferencesKey("menu_scale")
        val REQUIRE_BLUETOOTH_APPROVAL = booleanPreferencesKey("require_bluetooth_approval")
        val INCLUDE_FLOORPLAN_IN_BT_SYNC = booleanPreferencesKey("include_floorplan_in_bt_sync")
    }

    val settingsFlow: Flow<CartUserSettings> = context.dataStore.data.map { prefs ->
        val darkOverride = when (prefs[Keys.DARK_MODE_OVERRIDE]) {
            "dark" -> true
            "light" -> false
            else -> null
        }
        CartUserSettings(
            activeMapId = prefs[Keys.ACTIVE_MAP_ID] ?: DEFAULT_WAREHOUSE_MAP_ID,
            continuousScanToCart = prefs[Keys.CONTINUOUS_SCAN_TO_CART] ?: true,
            coldPriorityFirst = prefs[Keys.COLD_PRIORITY_FIRST] ?: true,
            selectedStartId = prefs[Keys.SELECTED_START_ID] ?: "",
            highContrastDarkMode = darkOverride,
            routeFlowColorHex = prefs[Keys.ROUTE_FLOW_COLOR_HEX] ?: DEFAULT_ROUTE_FLOW_COLOR_HEX,
            controlScale = (prefs[Keys.CONTROL_SCALE] ?: 1.0f).coerceIn(MIN_UI_SCALE, MAX_UI_SCALE),
            menuScale = (prefs[Keys.MENU_SCALE] ?: 1.0f).coerceIn(MIN_UI_SCALE, MAX_UI_SCALE),
            requireBluetoothApproval = prefs[Keys.REQUIRE_BLUETOOTH_APPROVAL] ?: true,
            includeFloorplanInBluetoothSync = prefs[Keys.INCLUDE_FLOORPLAN_IN_BT_SYNC] ?: false,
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

    suspend fun setSelectedStartId(startId: String) {
        context.dataStore.edit { it[Keys.SELECTED_START_ID] = startId }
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

    suspend fun setRouteFlowColorHex(hex: String) {
        context.dataStore.edit { it[Keys.ROUTE_FLOW_COLOR_HEX] = hex.trim() }
    }

    suspend fun setControlScale(scale: Float) {
        context.dataStore.edit {
            it[Keys.CONTROL_SCALE] = scale.coerceIn(MIN_UI_SCALE, MAX_UI_SCALE)
        }
    }

    suspend fun setMenuScale(scale: Float) {
        context.dataStore.edit {
            it[Keys.MENU_SCALE] = scale.coerceIn(MIN_UI_SCALE, MAX_UI_SCALE)
        }
    }

    suspend fun resetUiScaling() {
        context.dataStore.edit {
            it[Keys.CONTROL_SCALE] = 1.0f
            it[Keys.MENU_SCALE] = 1.0f
        }
    }

    suspend fun setRequireBluetoothApproval(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REQUIRE_BLUETOOTH_APPROVAL] = enabled }
    }

    suspend fun setIncludeFloorplanInBluetoothSync(enabled: Boolean) {
        context.dataStore.edit { it[Keys.INCLUDE_FLOORPLAN_IN_BT_SYNC] = enabled }
    }
}
