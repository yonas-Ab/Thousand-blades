package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.BladePalette
import com.example.model.SimulationSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.kiloBladePrefs: DataStore<Preferences> by preferencesDataStore(name = "kiloblade_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val PALETTE = stringPreferencesKey("palette")
        val BLADE_COUNT = intPreferencesKey("blade_count")
        val TRAIL_INTENSITY = floatPreferencesKey("trail_intensity")
        val GLOW_INTENSITY = floatPreferencesKey("glow_intensity")
        val RESPONSIVENESS = floatPreferencesKey("responsiveness")
        val USE_FRONT_CAMERA = booleanPreferencesKey("use_front_camera")
        val MIRROR_CAMERA = booleanPreferencesKey("mirror_camera")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val AUDIO_ENABLED = booleanPreferencesKey("audio_enabled")
        val CLEAN_TV_MODE = booleanPreferencesKey("clean_tv_mode")
        val SHOW_SOLO_CAM_PREVIEW = booleanPreferencesKey("show_solo_cam_preview")
        val SHOW_SOLO_CONTROLS_HUD = booleanPreferencesKey("show_solo_controls_hud")
        val SHOW_HAND_ANCHORS = booleanPreferencesKey("show_hand_anchors")
        val SHOW_FPS_COUNTER = booleanPreferencesKey("show_fps_counter")
        val ATTACKS_ENABLED = booleanPreferencesKey("attacks_enabled")
    }

    val settingsFlow: Flow<SimulationSettings> = context.kiloBladePrefs.data
        .catch { err ->
            if (err is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw err
        }
        .map { prefs ->
            val paletteName = prefs[Keys.PALETTE] ?: BladePalette.CYBER_CYAN.name
            val palette = runCatching { BladePalette.valueOf(paletteName) }
                .getOrDefault(BladePalette.CYBER_CYAN)
            SimulationSettings(
                palette = palette,
                bladeCount = (prefs[Keys.BLADE_COUNT] ?: 1000).coerceIn(400, 1200),
                trailIntensity = (prefs[Keys.TRAIL_INTENSITY] ?: 0.85f).coerceIn(0f, 1f),
                glowIntensity = (prefs[Keys.GLOW_INTENSITY] ?: 0.9f).coerceIn(0.2f, 1f),
                responsiveness = (prefs[Keys.RESPONSIVENESS] ?: 0.75f).coerceIn(0.2f, 1f),
                useFrontCamera = prefs[Keys.USE_FRONT_CAMERA] ?: true,
                mirrorCamera = prefs[Keys.MIRROR_CAMERA] ?: true,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                audioEnabled = prefs[Keys.AUDIO_ENABLED] ?: true,
                cleanTvMode = prefs[Keys.CLEAN_TV_MODE] ?: true,
                showSoloCameraPreview = prefs[Keys.SHOW_SOLO_CAM_PREVIEW] ?: false,
                showSoloControlsHud = prefs[Keys.SHOW_SOLO_CONTROLS_HUD] ?: true,
                showHandAnchorsOnArena = prefs[Keys.SHOW_HAND_ANCHORS] ?: true,
                showFpsCounter = prefs[Keys.SHOW_FPS_COUNTER] ?: true,
                attacksEnabled = prefs[Keys.ATTACKS_ENABLED] ?: false,
            )
        }

    suspend fun saveSettings(settings: SimulationSettings) {
        context.kiloBladePrefs.edit { prefs ->
            prefs[Keys.PALETTE] = settings.palette.name
            prefs[Keys.BLADE_COUNT] = settings.bladeCount
            prefs[Keys.TRAIL_INTENSITY] = settings.trailIntensity
            prefs[Keys.GLOW_INTENSITY] = settings.glowIntensity
            prefs[Keys.RESPONSIVENESS] = settings.responsiveness
            prefs[Keys.USE_FRONT_CAMERA] = settings.useFrontCamera
            prefs[Keys.MIRROR_CAMERA] = settings.mirrorCamera
            prefs[Keys.HAPTICS_ENABLED] = settings.hapticsEnabled
            prefs[Keys.AUDIO_ENABLED] = settings.audioEnabled
            prefs[Keys.CLEAN_TV_MODE] = settings.cleanTvMode
            prefs[Keys.SHOW_SOLO_CAM_PREVIEW] = settings.showSoloCameraPreview
            prefs[Keys.SHOW_SOLO_CONTROLS_HUD] = settings.showSoloControlsHud
            prefs[Keys.SHOW_HAND_ANCHORS] = settings.showHandAnchorsOnArena
            prefs[Keys.SHOW_FPS_COUNTER] = settings.showFpsCounter
            prefs[Keys.ATTACKS_ENABLED] = settings.attacksEnabled
        }
    }
}
