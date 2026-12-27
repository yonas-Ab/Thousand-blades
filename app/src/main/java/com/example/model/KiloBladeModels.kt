package com.example.model

import androidx.compose.runtime.Immutable

enum class BladeFormation(
    val displayName: String,
    val shortName: String,
    val gestureHint: String,
    val attackName: String,
) {
    HALO(
        displayName = "LOTUS HALO",
        shortName = "Halo",
        gestureHint = "Index Up",
        attackName = "PETAL BARRAGE",
    ),
    SHIELD_DOME(
        displayName = "AEGIS DOME",
        shortName = "Dome",
        gestureHint = "Four / Rock",
        attackName = "PULSE BREAKER",
    ),
    VORTEX(
        displayName = "BLADE VORTEX",
        shortName = "Vortex",
        gestureHint = "Peace Sign",
        attackName = "CYCLONE RISE",
    ),
    SPEAR_VOLLEY(
        displayName = "SPEAR VOLLEY",
        shortName = "Spears",
        gestureHint = "Three Fingers",
        attackName = "RAIL SALVO",
    ),
    RAZOR_WALL(
        displayName = "RAZOR WALL",
        shortName = "Wall",
        gestureHint = "Open Hand",
        attackName = "TSUNAMI SLASH",
    ),
    SPHERE(
        displayName = "DOUBLE SPHERE",
        shortName = "Spheres",
        gestureHint = "Closed Fist",
        attackName = "NOVA BURST",
    ),
    COLOSSAL_SWORD(
        displayName = "COLOSSAL BLADE",
        shortName = "Sword",
        gestureHint = "Two Hands",
        attackName = "HEAVEN SLAM",
    ),
}

enum class HandGesture(
    val label: String,
    val actionSummary: String,
    val mappedFormation: BladeFormation?,
) {
    NONE("SEARCHING", "Show hand or drag to guide blades", null),
    OPEN_PALM("OPEN HAND", "Wide sweeping razor wall", BladeFormation.RAZOR_WALL),
    FIST("CLOSED FIST", "Twin orbiting energy spheres", BladeFormation.SPHERE),
    PEACE("PEACE SIGN", "Swirling blade tornado vortex", BladeFormation.VORTEX),
    POINT_UP("INDEX UP", "Orbiting lotus halo rings", BladeFormation.HALO),
    FLAT_SWEEP("FOUR / ROCK", "Defensive geodesic dome shield", BladeFormation.SHIELD_DOME),
    THREE_FINGERS("THREE FINGERS", "Piercing rail-spear volley", BladeFormation.SPEAR_VOLLEY),
    DUAL_HAND_FUSE("DUAL FUSE", "1,000-blade colossal greatsword", BladeFormation.COLOSSAL_SWORD),
    FINGER_GUN("FINGER GUN", "All blades break free & flow where you point", null),
}

enum class BladePalette(
    val label: String,
    val primaryHex: Int,
    val secondaryHex: Int,
    val tertiaryHex: Int,
    val coreHex: Int,
    val gridHex: Int,
) {
    CYBER_CYAN(
        label = "Cyber Cyan",
        primaryHex = 0xFF00F0FF.toInt(),
        secondaryHex = 0xFFFF2A85.toInt(),
        tertiaryHex = 0xFF8B5CF6.toInt(),
        coreHex = 0xFFF0FEFF.toInt(),
        gridHex = 0xFF00B8D4.toInt(),
    ),
    CRIMSON_OVERDRIVE(
        label = "Crimson Edge",
        primaryHex = 0xFFFF2A5F.toInt(),
        secondaryHex = 0xFFFFB800.toInt(),
        tertiaryHex = 0xFF9D174D.toInt(),
        coreHex = 0xFFFFF1F2.toInt(),
        gridHex = 0xFFB91C1C.toInt(),
    ),
    PLASMA_MATRIX(
        label = "Plasma Mint",
        primaryHex = 0xFF00FFA3.toInt(),
        secondaryHex = 0xFF00D1FF.toInt(),
        tertiaryHex = 0xFF7C3AED.toInt(),
        coreHex = 0xFFECFFF7.toInt(),
        gridHex = 0xFF00A870.toInt(),
    ),
    HYPER_VIOLET(
        label = "Hyper Violet",
        primaryHex = 0xFFA855F7.toInt(),
        secondaryHex = 0xFF00F0FF.toInt(),
        tertiaryHex = 0xFFFF2A85.toInt(),
        coreHex = 0xFFFAF5FF.toInt(),
        gridHex = 0xFF7E22CE.toInt(),
    ),
}

@Immutable
data class SimulationSettings(
    val palette: BladePalette = BladePalette.CYBER_CYAN,
    val bladeCount: Int = 1000,
    val trailIntensity: Float = 0.85f,
    val glowIntensity: Float = 0.9f,
    val responsiveness: Float = 0.75f,
    val useFrontCamera: Boolean = true,
    val mirrorCamera: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val audioEnabled: Boolean = true,
    val cleanTvMode: Boolean = true,
    val showSoloCameraPreview: Boolean = false,
    val showSoloControlsHud: Boolean = true,
    val showHandAnchorsOnArena: Boolean = true,
    val showFpsCounter: Boolean = true,
    val attacksEnabled: Boolean = false,
)

@Immutable
data class TrackedPoint(
    val x: Float,
    val y: Float,
    val z: Float = 0f,
)

@Immutable
data class TrackedHand(
    val landmarks: List<TrackedPoint>,
    val isRightHand: Boolean,
    val gesture: HandGesture,
    val palmX: Float,
    val palmY: Float,
    val aimX: Float,
    val aimY: Float,
    val confidence: Float,
)

@Immutable
data class HandTrackingFrame(
    val hands: List<TrackedHand> = emptyList(),
    val primaryGesture: HandGesture = HandGesture.NONE,
    val isGunAiming: Boolean = false,
    val gunAimX: Float = 0.5f,
    val gunAimY: Float = 0.5f,
    val firePulseTimestampMs: Long = 0L,
    val frameTimestampMs: Long = 0L,
    val inferenceTimeMs: Int = 0,
    val delegateName: String = "CPU",
)

@Immutable
data class CastDisplayState(
    val isConnected: Boolean = false,
    val displayId: Int = -1,
    val displayName: String = "",
    val widthPx: Int = 0,
    val heightPx: Int = 0,
)

@Immutable
data class ArenaUiState(
    val activeFormation: BladeFormation = BladeFormation.HALO,
    val detectedGesture: HandGesture = HandGesture.NONE,
    val handCount: Int = 0,
    val isGunLocked: Boolean = false,
    val isCameraEnabled: Boolean = false,
    val hasCameraPermission: Boolean = false,
    val isHandEngineReady: Boolean = false,
    val handEngineError: String? = null,
    val delegateName: String = "CPU",
    val inferenceMs: Int = 0,
    val fps: Int = 60,
    val statusText: String = "Touch Control Active",
    val lastAttackBanner: String? = null,
    val attackBannerId: Long = 0L,
    val aimNormX: Float = 0.5f,
    val aimNormY: Float = 0.48f,
    val isTouchControlling: Boolean = false,
    val castState: CastDisplayState = CastDisplayState(),
    val settings: SimulationSettings = SimulationSettings(),
    val trackingFrame: HandTrackingFrame = HandTrackingFrame(),
    val showSettingsSheet: Boolean = false,
    val showGestureSheet: Boolean = false,
    val showCastSheet: Boolean = false,
    val showCameraRationale: Boolean = false,
    val isPipExpanded: Boolean = false,
)
