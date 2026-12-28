package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.FractionPrecision
import com.example.model.ThemePreference
import com.example.model.UnitSystem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.roofPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "apex_roof_prefs")

data class StoredPreferences(
    val unitSystem: UnitSystem = UnitSystem.IMPERIAL,
    val themePreference: ThemePreference = ThemePreference.LIGHT,
    val fractionPrecision: FractionPrecision = FractionPrecision.SIXTEENTH,
    val lastPitchPer12: Double = 6.0
)

class RoofPreferencesRepository(private val context: Context) {

    private object Keys {
        val UNIT_SYSTEM = stringPreferencesKey("unit_system")
        val THEME_PREF = stringPreferencesKey("theme_preference")
        val FRACTION_PRECISION = stringPreferencesKey("fraction_precision")
        val LAST_PITCH = doublePreferencesKey("last_pitch_per_12")
    }

    val preferencesFlow: Flow<StoredPreferences> = context.roofPrefsDataStore.data
        .catch { e ->
            if (e is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw e
            }
        }
        .map { prefs ->
            val unit = prefs[Keys.UNIT_SYSTEM]
                ?.let { name -> UnitSystem.entries.firstOrNull { it.name == name } }
                ?: UnitSystem.IMPERIAL
            val theme = prefs[Keys.THEME_PREF]
                ?.let { name -> ThemePreference.entries.firstOrNull { it.name == name } }
                ?: ThemePreference.LIGHT
            val precision = prefs[Keys.FRACTION_PRECISION]
                ?.let { name -> FractionPrecision.entries.firstOrNull { it.name == name } }
                ?: FractionPrecision.SIXTEENTH
            val pitch = prefs[Keys.LAST_PITCH]?.coerceIn(0.0, 36.0) ?: 6.0
            StoredPreferences(
                unitSystem = unit,
                themePreference = theme,
                fractionPrecision = precision,
                lastPitchPer12 = pitch
            )
        }

    suspend fun setUnitSystem(unitSystem: UnitSystem) {
        context.roofPrefsDataStore.edit { it[Keys.UNIT_SYSTEM] = unitSystem.name }
    }

    suspend fun setThemePreference(themePreference: ThemePreference) {
        context.roofPrefsDataStore.edit { it[Keys.THEME_PREF] = themePreference.name }
    }

    suspend fun setFractionPrecision(precision: FractionPrecision) {
        context.roofPrefsDataStore.edit { it[Keys.FRACTION_PRECISION] = precision.name }
    }

    suspend fun setLastPitch(pitchPer12: Double) {
        context.roofPrefsDataStore.edit { it[Keys.LAST_PITCH] = pitchPer12.coerceIn(0.0, 36.0) }
    }
}
