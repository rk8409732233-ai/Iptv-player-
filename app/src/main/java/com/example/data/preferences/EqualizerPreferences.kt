package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.playerSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "lumina_audio_player_prefs"
)

data class EqualizerPreset(
    val name: String,
    val bandsDb: List<Float>, // 5 normalized bands: 60Hz, 230Hz, 910Hz, 3.6kHz, 14kHz (-12..+12 dB)
    val bassBoost: Int,       // 0..1000
    val virtualizer: Int      // 0..1000
)

val BUILT_IN_EQ_PRESETS = listOf(
    EqualizerPreset("Balanced", listOf(0f, 0f, 0f, 0f, 0f), 0, 0),
    EqualizerPreset("Cinema", listOf(4.5f, 2.0f, 0.5f, 3.0f, 4.0f), 450, 500),
    EqualizerPreset("Bass Boost", listOf(8.5f, 5.0f, 0.5f, 1.0f, 2.0f), 800, 250),
    EqualizerPreset("Sports Live", listOf(3.0f, 1.5f, 4.0f, 3.5f, 2.5f), 300, 650),
    EqualizerPreset("Vocal News", listOf(-2.5f, 1.0f, 5.5f, 4.5f, 1.0f), 0, 150),
    EqualizerPreset("Night Mode", listOf(-4.0f, 1.5f, 3.5f, 2.0f, -1.5f), 0, 200),
    EqualizerPreset("Concert", listOf(5.0f, 3.0f, -1.0f, 3.5f, 5.5f), 550, 700),
    EqualizerPreset("Rock", listOf(5.5f, 2.5f, -1.5f, 4.0f, 5.0f), 500, 350)
)

data class EqualizerSettings(
    val enabled: Boolean = true,
    val presetName: String = "Balanced",
    val bandLevelsDb: List<Float> = listOf(0f, 0f, 0f, 0f, 0f),
    val bassBoostStrength: Int = 0,
    val virtualizerStrength: Int = 0,
    val playbackSpeed: Float = 1.0f,
    val resizeModeIndex: Int = 0
)

class EqualizerPreferencesRepository(private val context: Context) {

    private object Keys {
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val PRESET_NAME = stringPreferencesKey("eq_preset_name")
        val BAND_LEVELS = stringPreferencesKey("eq_band_levels_db")
        val BASS_BOOST = intPreferencesKey("eq_bass_boost")
        val VIRTUALIZER = intPreferencesKey("eq_virtualizer")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val RESIZE_MODE = intPreferencesKey("resize_mode")
    }

    val settingsFlow: Flow<EqualizerSettings> = context.playerSettingsDataStore.data.map { prefs ->
        val rawBands = prefs[Keys.BAND_LEVELS].orEmpty()
        val parsedBands = rawBands
            .split(",")
            .mapNotNull { it.trim().toFloatOrNull() }
            .takeIf { it.size == 5 }
            ?: listOf(0f, 0f, 0f, 0f, 0f)

        EqualizerSettings(
            enabled = prefs[Keys.EQ_ENABLED] ?: true,
            presetName = prefs[Keys.PRESET_NAME] ?: "Balanced",
            bandLevelsDb = parsedBands,
            bassBoostStrength = (prefs[Keys.BASS_BOOST] ?: 0).coerceIn(0, 1000),
            virtualizerStrength = (prefs[Keys.VIRTUALIZER] ?: 0).coerceIn(0, 1000),
            playbackSpeed = (prefs[Keys.PLAYBACK_SPEED] ?: 1.0f).coerceIn(0.25f, 2.5f),
            resizeModeIndex = prefs[Keys.RESIZE_MODE] ?: 0
        )
    }

    suspend fun updateEqualizerSettings(settings: EqualizerSettings) {
        context.playerSettingsDataStore.edit { prefs ->
            prefs[Keys.EQ_ENABLED] = settings.enabled
            prefs[Keys.PRESET_NAME] = settings.presetName
            prefs[Keys.BAND_LEVELS] = settings.bandLevelsDb.joinToString(",") { "%.2f".format(it) }
            prefs[Keys.BASS_BOOST] = settings.bassBoostStrength.coerceIn(0, 1000)
            prefs[Keys.VIRTUALIZER] = settings.virtualizerStrength.coerceIn(0, 1000)
        }
    }

    suspend fun updatePlaybackPreferences(speed: Float, resizeModeIndex: Int) {
        context.playerSettingsDataStore.edit { prefs ->
            prefs[Keys.PLAYBACK_SPEED] = speed.coerceIn(0.25f, 2.5f)
            prefs[Keys.RESIZE_MODE] = resizeModeIndex
        }
    }
}
