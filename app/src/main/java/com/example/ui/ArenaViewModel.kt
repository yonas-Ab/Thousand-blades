package com.example.ui

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.camera.core.ImageProxy
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.CyberAudioEngine
import com.example.casting.TvDisplayManager
import com.example.data.SettingsRepository
import com.example.model.ArenaUiState
import com.example.model.BladeFormation
import com.example.model.BladePalette
import com.example.model.CastDisplayState
import com.example.model.HandGesture
import com.example.model.HandTrackingFrame
import com.example.model.SimulationSettings
import com.example.simulation.BladeSimulationEngine
import com.example.tracking.HandTrackerManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

class ArenaViewModel(application: Application) : AndroidViewModel(application) {

    val engine = BladeSimulationEngine()
    private val settingsRepo = SettingsRepository(application)
    private val audioEngine = CyberAudioEngine(application)
    private val analysisExecutor = Executors.newSingleThreadExecutor()

    private val _uiState = MutableStateFlow(ArenaUiState())
    val uiState: StateFlow<ArenaUiState> = _uiState.asStateFlow()

    private val handTracker = HandTrackerManager(
        context = application,
        onTrackingFrame = ::onHandFrame,
        onStatusChanged = ::onHandEngineStatus,
    )

    val tvDisplayManager = TvDisplayManager(
        context = application,
        engine = engine,
        onCastStateChanged = ::onCastStateChanged,
    )

    private var lastGestureApplied: HandGesture = HandGesture.NONE
    private var lastTouchTimeMs: Long = 0L

    init {
        val granted = ContextCompat.checkSelfPermission(
            application,
            android.Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED
        _uiState.update { it.copy(hasCameraPermission = granted) }

        viewModelScope.launch {
            settingsRepo.settingsFlow.collect { saved ->
                applySettingsToEngine(saved)
                _uiState.update { it.copy(settings = saved) }
            }
        }

        // Poll FPS cleanly every 400ms so UI never recomposes at 60Hz!
        viewModelScope.launch {
            while (true) {
                delay(400L)
                val fps = engine.currentFps
                if (_uiState.value.fps != fps) {
                    _uiState.update { it.copy(fps = fps) }
                }
            }
        }
    }

    fun attachActivity(activity: Activity) {
        tvDisplayManager.attachActivity(activity)
    }

    fun detachActivity() {
        tvDisplayManager.detachActivity()
    }

    fun onCameraPermissionResult(granted: Boolean) {
        _uiState.update {
            it.copy(
                hasCameraPermission = granted,
                showCameraRationale = false,
                isCameraEnabled = granted,
                statusText = if (granted) "Booting Hand Engine…" else "Touch Control Active",
            )
        }
        if (granted) {
            handTracker.initializeAsync(analysisExecutor)
        }
    }

    fun toggleCameraRequested() {
        val current = _uiState.value
        if (current.isCameraEnabled) {
            engine.updateHandAnchors(false, 0.5f, 0.5f, false, false, 0.5f, 0.5f, false)
            _uiState.update {
                it.copy(
                    isCameraEnabled = false,
                    detectedGesture = HandGesture.NONE,
                    handCount = 0,
                    isGunLocked = false,
                    trackingFrame = HandTrackingFrame(),
                    statusText = "Touch Control Active",
                )
            }
            return
        }

        if (current.hasCameraPermission) {
            _uiState.update {
                it.copy(
                    isCameraEnabled = true,
                    statusText = if (it.isHandEngineReady) "Show Hand to Control" else "Booting Hand Engine…",
                )
            }
            handTracker.initializeAsync(analysisExecutor)
        } else {
            _uiState.update { it.copy(showCameraRationale = true) }
        }
    }

    fun dismissCameraRationale() {
        _uiState.update { it.copy(showCameraRationale = false) }
    }

    fun analyzeCameraFrame(imageProxy: ImageProxy) {
        if (!_uiState.value.isCameraEnabled) {
            imageProxy.close()
            return
        }
        handTracker.processImageProxy(imageProxy, isFrontCamera = _uiState.value.settings.useFrontCamera)
    }

    fun selectFormation(formation: BladeFormation, playFeedback: Boolean = true) {
        val changed = engine.formation != formation || engine.isGunMode
        engine.isGunMode = false
        engine.setFormation(formation)
        if (changed && playFeedback) {
            audioEngine.playMorphWhoosh()
        }
        _uiState.update { it.copy(activeFormation = formation, isGunLocked = false) }
    }

    fun onTouchAim(normX: Float, normY: Float, isGunDrag: Boolean = false) {
        lastTouchTimeMs = SystemClock.uptimeMillis()
        val x = normX.coerceIn(0.03f, 0.97f)
        val y = normY.coerceIn(0.03f, 0.97f)
        val gunActive = isGunDrag || _uiState.value.isGunLocked
        engine.setAimNormalized(x, y, gunMode = gunActive, originX = 0.5f, originY = 0.9f)
        _uiState.update {
            it.copy(
                aimNormX = x,
                aimNormY = y,
                isTouchControlling = true,
                statusText = when {
                    gunActive && it.settings.attacksEnabled -> "GUN LOCK // FIRE READY"
                    gunActive -> "FREE FLOW // DRAG TO GUIDE"
                    else -> "Touch Guiding"
                },
            )
        }
    }

    fun onTouchRelease() {
        _uiState.update { it.copy(isTouchControlling = false) }
    }

    fun unleashAttack() {
        val current = _uiState.value
        if (!current.settings.attacksEnabled) return
        if (current.isGunLocked) {
            engine.triggerGunBarrage(burstCount = 140)
            audioEngine.playGunFire()
            showAttackBanner("BARRAGE FIRED")
        } else {
            val heavy = current.activeFormation == BladeFormation.COLOSSAL_SWORD ||
                current.activeFormation == BladeFormation.SPHERE
            engine.triggerSignatureAttack()
            audioEngine.playAttackStrike(heavy = heavy)
            showAttackBanner(current.activeFormation.attackName)
        }
    }

    fun toggleGunLockManual() {
        val next = !_uiState.value.isGunLocked
        val attacks = _uiState.value.settings.attacksEnabled
        engine.setAimNormalized(
            _uiState.value.aimNormX,
            _uiState.value.aimNormY,
            gunMode = next,
            originX = 0.5f,
            originY = 0.9f,
        )
        _uiState.update {
            it.copy(
                isGunLocked = next,
                statusText = when {
                    next && attacks -> "GUN LOCK // FIRE READY"
                    next -> "FREE FLOW // DRAG TO GUIDE"
                    else -> "Touch Control Active"
                },
            )
        }
    }

    fun flipCamera() {
        val updated = _uiState.value.settings.copy(useFrontCamera = !_uiState.value.settings.useFrontCamera)
        updateSettings(updated)
    }

    fun togglePipExpanded() {
        _uiState.update { it.copy(isPipExpanded = !it.isPipExpanded) }
    }

    fun toggleSoloCameraPreview() {
        val current = _uiState.value.settings
        updateSettings(current.copy(showSoloCameraPreview = !current.showSoloCameraPreview))
    }

    fun toggleSoloControlsHud() {
        val current = _uiState.value.settings
        updateSettings(current.copy(showSoloControlsHud = !current.showSoloControlsHud))
    }

    fun setSettingsSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showSettingsSheet = visible) }
    }

    fun setGestureSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showGestureSheet = visible) }
    }

    fun setCastSheetVisible(visible: Boolean) {
        if (visible) {
            tvDisplayManager.refreshDisplays()
        }
        _uiState.update { it.copy(showCastSheet = visible) }
    }

    fun openSystemCastSettings(ctx: Context) {
        tvDisplayManager.openSystemCastSettings(ctx)
    }

    fun updateSettings(newSettings: SimulationSettings) {
        applySettingsToEngine(newSettings)
        _uiState.update { it.copy(settings = newSettings) }
        viewModelScope.launch { settingsRepo.saveSettings(newSettings) }
    }

    fun setPalette(palette: BladePalette) {
        updateSettings(_uiState.value.settings.copy(palette = palette))
    }

    private fun applySettingsToEngine(settings: SimulationSettings) {
        engine.palette = settings.palette
        engine.activeCount = settings.bladeCount
        engine.trailIntensity = settings.trailIntensity
        engine.glowIntensity = settings.glowIntensity
        engine.responsiveness = settings.responsiveness
        engine.showHandAnchors = settings.showHandAnchorsOnArena
        engine.attacksEnabled = settings.attacksEnabled
        handTracker.mirrorHorizontal = settings.mirrorCamera
        audioEngine.audioEnabled = settings.audioEnabled
        audioEngine.hapticsEnabled = settings.hapticsEnabled
        tvDisplayManager.setWatermarkEnabled(!settings.cleanTvMode)
    }

    private fun onHandEngineStatus(ready: Boolean, delegate: String, error: String?) {
        _uiState.update {
            it.copy(
                isHandEngineReady = ready,
                delegateName = delegate,
                handEngineError = error,
                statusText = error ?: if (it.isCameraEnabled) "Show Hand to Control" else it.statusText,
            )
        }
    }

    private fun onCastStateChanged(castState: CastDisplayState) {
        _uiState.update { it.copy(castState = castState) }
    }

    private fun onHandFrame(frame: HandTrackingFrame, didFireGun: Boolean) {
        if (!_uiState.value.isCameraEnabled) return

        val nowMs = SystemClock.uptimeMillis()
        val touchOverride = (nowMs - lastTouchTimeMs) < 900L && frame.hands.isEmpty()

        val first = frame.hands.getOrNull(0)
        val second = frame.hands.getOrNull(1)
        engine.updateHandAnchors(
            hasFirst = first != null,
            x1 = first?.palmX ?: 0.5f,
            y1 = first?.palmY ?: 0.5f,
            gun1 = first?.gesture == HandGesture.FINGER_GUN,
            hasSecond = second != null,
            x2 = second?.palmX ?: 0.5f,
            y2 = second?.palmY ?: 0.5f,
            gun2 = second?.gesture == HandGesture.FINGER_GUN,
        )

        if (!touchOverride && frame.hands.isNotEmpty()) {
            val aimOriginX = first?.palmX ?: 0.5f
            val aimOriginY = first?.palmY ?: 0.5f
            engine.setAimNormalized(
                normX = frame.gunAimX,
                normY = frame.gunAimY,
                gunMode = frame.isGunAiming,
                originX = aimOriginX,
                originY = aimOriginY,
            )

            // Apply gesture-mapped formation morph cleanly when gesture changes
            val mappedFormation = frame.primaryGesture.mappedFormation
            if (mappedFormation != null && frame.primaryGesture != lastGestureApplied) {
                engine.setFormation(mappedFormation)
                audioEngine.playMorphWhoosh()
            }
            lastGestureApplied = frame.primaryGesture

            val attacksOn = _uiState.value.settings.attacksEnabled
            if (attacksOn && didFireGun) {
                engine.triggerGunBarrage(burstCount = 120)
                audioEngine.playGunFire()
                showAttackBanner("GUN VOLLEY!")
            }
        }

        val attacksOn = _uiState.value.settings.attacksEnabled
        val status = when {
            frame.isGunAiming && attacksOn -> "GUN LOCK // FLICK THUMB TO FIRE"
            frame.isGunAiming -> "FREE FLOW // POINT TO MOVE BLADES"
            frame.hands.size >= 2 && frame.primaryGesture == HandGesture.DUAL_HAND_FUSE -> "DUAL FUSE // COLOSSAL BLADE"
            frame.primaryGesture == HandGesture.FIST -> "DOUBLE SPHERE ACTIVE"
            frame.hands.isNotEmpty() -> "${frame.primaryGesture.label} DETECTED"
            else -> "No Hand — Drag to Guide"
        }

        _uiState.update {
            it.copy(
                trackingFrame = frame,
                activeFormation = engine.formation,
                detectedGesture = frame.primaryGesture,
                handCount = frame.hands.size,
                isGunLocked = frame.isGunAiming,
                inferenceMs = frame.inferenceTimeMs,
                delegateName = frame.delegateName,
                aimNormX = if (frame.hands.isNotEmpty()) frame.gunAimX else it.aimNormX,
                aimNormY = if (frame.hands.isNotEmpty()) frame.gunAimY else it.aimNormY,
                statusText = status,
            )
        }
    }

    private fun showAttackBanner(label: String) {
        val id = SystemClock.uptimeMillis()
        _uiState.update { it.copy(lastAttackBanner = label, attackBannerId = id) }
        viewModelScope.launch {
            delay(850L)
            _uiState.update { current ->
                if (current.attackBannerId == id) current.copy(lastAttackBanner = null) else current
            }
        }
    }

    override fun onCleared() {
        tvDisplayManager.detachActivity()
        handTracker.close()
        audioEngine.release()
        analysisExecutor.shutdown()
        super.onCleared()
    }
}
