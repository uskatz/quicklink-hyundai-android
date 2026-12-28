package com.quicklink.hyundai.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.quicklink.hyundai.model.AuthToken
import com.quicklink.hyundai.model.ClimateOptions
import com.quicklink.hyundai.model.Credentials
import com.quicklink.hyundai.model.DefaultPresets
import com.quicklink.hyundai.model.FavoritePreset
import com.quicklink.hyundai.model.Vehicle
import com.quicklink.hyundai.model.VehicleStatus
import com.quicklink.hyundai.model.WidgetConfig
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Persists sensitive credentials and tokens inside Android Keystore-backed
 * [EncryptedSharedPreferences], and non-sensitive app/widget state in standard preferences.
 */
class SecurePreferencesStore(context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val securePrefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            SECURE_PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    private val appPrefs: SharedPreferences =
        context.getSharedPreferences(APP_PREFS_NAME, Context.MODE_PRIVATE)

    fun saveCredentials(credentials: Credentials) {
        securePrefs.edit()
            .putString(KEY_CREDENTIALS, json.encodeToString(credentials))
            .apply()
    }

    fun getCredentials(): Credentials? {
        val raw = securePrefs.getString(KEY_CREDENTIALS, null) ?: return null
        return runCatching { json.decodeFromString<Credentials>(raw) }.getOrNull()
    }

    fun saveToken(token: AuthToken?) {
        val editor = securePrefs.edit()
        if (token == null) {
            editor.remove(KEY_TOKEN)
        } else {
            editor.putString(KEY_TOKEN, json.encodeToString(token))
        }
        editor.apply()
    }

    fun getToken(): AuthToken? {
        val raw = securePrefs.getString(KEY_TOKEN, null) ?: return null
        return runCatching { json.decodeFromString<AuthToken>(raw) }.getOrNull()
    }

    fun clearSession() {
        securePrefs.edit().clear().apply()
        appPrefs.edit()
            .remove(KEY_VEHICLES)
            .remove(KEY_SELECTED_VEHICLE_ID)
            .remove(KEY_STATUS_MAP)
            .putBoolean(KEY_DEMO_MODE, false)
            .apply()
    }

    fun isDemoMode(): Boolean = appPrefs.getBoolean(KEY_DEMO_MODE, false)

    fun setDemoMode(enabled: Boolean) {
        appPrefs.edit().putBoolean(KEY_DEMO_MODE, enabled).apply()
    }

    fun saveVehicles(vehicles: List<Vehicle>) {
        appPrefs.edit().putString(KEY_VEHICLES, json.encodeToString(vehicles)).apply()
    }

    fun getVehicles(): List<Vehicle> {
        val raw = appPrefs.getString(KEY_VEHICLES, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<Vehicle>>(raw) }.getOrDefault(emptyList())
    }

    fun saveSelectedVehicleId(regId: String?) {
        appPrefs.edit().putString(KEY_SELECTED_VEHICLE_ID, regId).apply()
    }

    fun getSelectedVehicleId(): String? = appPrefs.getString(KEY_SELECTED_VEHICLE_ID, null)

    fun saveVehicleStatus(regId: String, status: VehicleStatus) {
        val map = getAllStatuses().toMutableMap()
        map[regId] = status
        appPrefs.edit().putString(KEY_STATUS_MAP, json.encodeToString(map)).apply()
    }

    fun getVehicleStatus(regId: String): VehicleStatus? = getAllStatuses()[regId]

    private fun getAllStatuses(): Map<String, VehicleStatus> {
        val raw = appPrefs.getString(KEY_STATUS_MAP, null) ?: return emptyMap()
        return runCatching { json.decodeFromString<Map<String, VehicleStatus>>(raw) }
            .getOrDefault(emptyMap())
    }

    fun getActiveClimateOptions(): ClimateOptions {
        val raw = appPrefs.getString(KEY_ACTIVE_CLIMATE, null) ?: return ClimateOptions()
        return runCatching { json.decodeFromString<ClimateOptions>(raw) }.getOrDefault(ClimateOptions())
    }

    fun saveActiveClimateOptions(options: ClimateOptions) {
        appPrefs.edit().putString(KEY_ACTIVE_CLIMATE, json.encodeToString(options)).apply()
    }

    fun getFavorites(): List<FavoritePreset> {
        val raw = appPrefs.getString(KEY_FAVORITES, null)
        if (raw == null) {
            val defaults = DefaultPresets.initialFavorites()
            saveFavorites(defaults)
            return defaults
        }
        return runCatching { json.decodeFromString<List<FavoritePreset>>(raw) }
            .getOrElse { DefaultPresets.initialFavorites() }
    }

    fun saveFavorites(favorites: List<FavoritePreset>) {
        appPrefs.edit().putString(KEY_FAVORITES, json.encodeToString(favorites)).apply()
    }

    fun getWidgetConfig(appWidgetId: Int): WidgetConfig? {
        val raw = appPrefs.getString("$KEY_WIDGET_PREFIX$appWidgetId", null) ?: return null
        return runCatching { json.decodeFromString<WidgetConfig>(raw) }.getOrNull()
    }

    fun saveWidgetConfig(config: WidgetConfig) {
        appPrefs.edit()
            .putString("$KEY_WIDGET_PREFIX${config.appWidgetId}", json.encodeToString(config))
            .apply()
    }

    fun deleteWidgetConfig(appWidgetId: Int) {
        appPrefs.edit().remove("$KEY_WIDGET_PREFIX$appWidgetId").apply()
    }

    fun savePendingPinConfig(config: WidgetConfig) {
        appPrefs.edit().putString(KEY_PENDING_PIN_WIDGET, json.encodeToString(config)).apply()
    }

    fun consumePendingPinConfig(): WidgetConfig? {
        val raw = appPrefs.getString(KEY_PENDING_PIN_WIDGET, null) ?: return null
        appPrefs.edit().remove(KEY_PENDING_PIN_WIDGET).apply()
        return runCatching { json.decodeFromString<WidgetConfig>(raw) }.getOrNull()
    }

    companion object {
        private const val SECURE_PREFS_NAME = "quicklink_secure_prefs"
        private const val APP_PREFS_NAME = "quicklink_app_prefs"

        private const val KEY_CREDENTIALS = "credentials_json"
        private const val KEY_TOKEN = "auth_token_json"
        private const val KEY_DEMO_MODE = "demo_mode"
        private const val KEY_VEHICLES = "vehicles_json"
        private const val KEY_SELECTED_VEHICLE_ID = "selected_vehicle_id"
        private const val KEY_STATUS_MAP = "vehicle_status_map"
        private const val KEY_ACTIVE_CLIMATE = "active_climate_options"
        private const val KEY_FAVORITES = "favorites_json"
        private const val KEY_WIDGET_PREFIX = "widget_cfg_"
        private const val KEY_PENDING_PIN_WIDGET = "pending_pin_widget"
    }
}
