package com.example.tracking

import com.example.model.HandGesture
import com.example.model.TrackedHand
import com.example.model.TrackedPoint
import kotlin.math.sqrt

/**
 * Classifies MediaPipe 21-point hand landmarks into KiloBlade gestures with hysteresis debouncing,
 * two-hand Colossal Greatsword fusion, and Finger-Gun ray aiming + thumb-flick fire detection.
 */
class GestureClassifier {

    companion object {
        // MediaPipe landmark indices
        const val WRIST = 0
        const val THUMB_CMC = 1
        const val THUMB_MCP = 2
        const val THUMB_IP = 3
        const val THUMB_TIP = 4
        const val INDEX_MCP = 5
        const val INDEX_PIP = 6
        const val INDEX_TIP = 8
        const val MIDDLE_MCP = 9
        const val MIDDLE_PIP = 10
        const val MIDDLE_TIP = 12
        const val RING_MCP = 13
        const val RING_PIP = 14
        const val RING_TIP = 16
        const val PINKY_MCP = 17
        const val PINKY_PIP = 18
        const val PINKY_TIP = 20

        private const val DEBOUNCE_HOLD_MS = 110L
        private const val FIRE_COOLDOWN_MS = 230L
    }

    private var candidateGesture: HandGesture = HandGesture.NONE
    private var candidateStartMs: Long = 0L
    private var stableGesture: HandGesture = HandGesture.NONE

    private var prevThumbIndexRatio: Float = 0.8f
    private var lastFireMs: Long = 0L

    private val aimFilter = Point2DOneEuroFilter(minCutoff = 1.4f, beta = 0.16f)

    data class ClassificationResult(
        val hands: List<TrackedHand>,
        val stableGesture: HandGesture,
        val isGunAiming: Boolean,
        val gunAimX: Float,
        val gunAimY: Float,
        val didFireGun: Boolean,
    )

    fun reset() {
        candidateGesture = HandGesture.NONE
        stableGesture = HandGesture.NONE
        candidateStartMs = 0L
        prevThumbIndexRatio = 0.8f
        aimFilter.reset()
    }

    fun classify(
        rawHands: List<Pair<List<TrackedPoint>, Boolean>>,
        timestampMs: Long,
    ): ClassificationResult {
        if (rawHands.isEmpty()) {
            val debounced = debounce(HandGesture.NONE, timestampMs)
            return ClassificationResult(
                hands = emptyList(),
                stableGesture = debounced,
                isGunAiming = false,
                gunAimX = 0.5f,
                gunAimY = 0.5f,
                didFireGun = false,
            )
        }

        val classifiedHands = ArrayList<TrackedHand>(rawHands.size)
        var didFire = false

        for ((pts, isRight) in rawHands) {
            if (pts.size < 21) continue
            val palmX = (pts[WRIST].x + pts[INDEX_MCP].x + pts[MIDDLE_MCP].x + pts[PINKY_MCP].x) * 0.25f
            val palmY = (pts[WRIST].y + pts[INDEX_MCP].y + pts[MIDDLE_MCP].y + pts[PINKY_MCP].y) * 0.25f

            val palmSize = dist(pts[WRIST], pts[MIDDLE_MCP]).coerceAtLeast(0.04f)
            val thumbUp = isThumbExtended(pts, palmSize)
            val indexUp = isFingerExtended(pts[WRIST], pts[INDEX_PIP], pts[INDEX_TIP], palmSize)
            val middleUp = isFingerExtended(pts[WRIST], pts[MIDDLE_PIP], pts[MIDDLE_TIP], palmSize)
            val ringUp = isFingerExtended(pts[WRIST], pts[RING_PIP], pts[RING_TIP], palmSize)
            val pinkyUp = isFingerExtended(pts[WRIST], pts[PINKY_PIP], pts[PINKY_TIP], palmSize)

            // Index pointing ray projection (extends smoothly past fingertip so hand points cleanly across TV!)
            val rayDx = pts[INDEX_TIP].x - pts[INDEX_MCP].x
            val rayDy = pts[INDEX_TIP].y - pts[INDEX_MCP].y
            val rawAimX = (pts[INDEX_TIP].x + rayDx * 2.15f).coerceIn(0.04f, 0.96f)
            val rawAimY = (pts[INDEX_TIP].y + rayDy * 2.15f).coerceIn(0.04f, 0.96f)

            val gesture = when {
                // Finger Gun: index extended, middle/ring/pinky curled, thumb raised up or cocked
                // Frees all 1,000 swords from any shape so they flow wherever you point
                indexUp && !middleUp && !ringUp && !pinkyUp && thumbUp -> {
                    val thumbIndexRatio = dist(pts[THUMB_TIP], pts[INDEX_PIP]) / palmSize
                    // Detect quick downward thumb-flick (only used if Attack Features are enabled in Settings)
                    if (prevThumbIndexRatio - thumbIndexRatio > 0.20f && (timestampMs - lastFireMs) > FIRE_COOLDOWN_MS) {
                        didFire = true
                        lastFireMs = timestampMs
                    }
                    prevThumbIndexRatio = thumbIndexRatio
                    HandGesture.FINGER_GUN
                }
                // Index Up (thumb tucked) -> Lotus Halo
                indexUp && !middleUp && !ringUp && !pinkyUp -> HandGesture.POINT_UP
                // Peace / V Sign -> Swirling Blade Tornado Vortex
                indexUp && middleUp && !ringUp && !pinkyUp -> HandGesture.PEACE
                // Three Fingers -> Piercing Spear Volley
                indexUp && middleUp && ringUp && !pinkyUp -> HandGesture.THREE_FINGERS
                // Four fingers / Rock -> Defensive Dome Shield
                (indexUp && middleUp && ringUp && pinkyUp && !thumbUp) ||
                    (indexUp && !middleUp && !ringUp && pinkyUp) -> HandGesture.FLAT_SWEEP
                // Open Hand -> Wide Sweeping Razor Wall
                indexUp && middleUp && ringUp && pinkyUp && thumbUp -> HandGesture.OPEN_PALM
                // Closed Fist -> Double Orbiting Spheres
                !indexUp && !middleUp && !ringUp && !pinkyUp -> HandGesture.FIST
                else -> HandGesture.OPEN_PALM
            }

            classifiedHands.add(
                TrackedHand(
                    landmarks = pts,
                    isRightHand = isRight,
                    gesture = gesture,
                    palmX = palmX,
                    palmY = palmY,
                    aimX = if (gesture == HandGesture.FINGER_GUN) rawAimX else palmX,
                    aimY = if (gesture == HandGesture.FINGER_GUN) rawAimY else palmY,
                    confidence = 1f,
                )
            )
        }

        // Check Two-Hand Special Combos
        val rawCombinedGesture: HandGesture = when {
            classifiedHands.any { it.gesture == HandGesture.FINGER_GUN } -> HandGesture.FINGER_GUN
            classifiedHands.size >= 2 -> {
                val h1 = classifiedHands[0]
                val h2 = classifiedHands[1]
                when {
                    // Both fists -> Twin Energy Spheres!
                    h1.gesture == HandGesture.FIST && h2.gesture == HandGesture.FIST -> HandGesture.FIST
                    // Two open/flat hands together or raised -> Colossal 1,000-Blade Greatsword!
                    else -> HandGesture.DUAL_HAND_FUSE
                }
            }
            classifiedHands.isNotEmpty() -> classifiedHands[0].gesture
            else -> HandGesture.NONE
        }

        val stable = debounce(rawCombinedGesture, timestampMs)
        val gunHand = classifiedHands.firstOrNull { it.gesture == HandGesture.FINGER_GUN }
        val isGun = gunHand != null && stable == HandGesture.FINGER_GUN

        val targetX = gunHand?.aimX ?: classifiedHands.firstOrNull()?.palmX ?: 0.5f
        val targetY = gunHand?.aimY ?: classifiedHands.firstOrNull()?.palmY ?: 0.5f
        val (smoothAimX, smoothAimY) = aimFilter.filter(targetX, targetY, timestampMs / 1000.0)

        return ClassificationResult(
            hands = classifiedHands,
            stableGesture = stable,
            isGunAiming = isGun,
            gunAimX = smoothAimX.coerceIn(0.03f, 0.97f),
            gunAimY = smoothAimY.coerceIn(0.03f, 0.97f),
            didFireGun = didFire,
        )
    }

    private fun debounce(incoming: HandGesture, timestampMs: Long): HandGesture {
        // Finger gun feels best with snappy response
        val holdThreshold = if (incoming == HandGesture.FINGER_GUN) 55L else DEBOUNCE_HOLD_MS
        if (incoming == stableGesture) {
            candidateGesture = incoming
            candidateStartMs = timestampMs
            return stableGesture
        }
        if (incoming != candidateGesture) {
            candidateGesture = incoming
            candidateStartMs = timestampMs
            return stableGesture
        }
        if (timestampMs - candidateStartMs >= holdThreshold) {
            stableGesture = incoming
        }
        return stableGesture
    }

    private fun isFingerExtended(
        wrist: TrackedPoint,
        pip: TrackedPoint,
        tip: TrackedPoint,
        palmSize: Float,
    ): Boolean {
        val tipDist = dist(wrist, tip)
        val pipDist = dist(wrist, pip)
        return tipDist > pipDist * 1.14f && tipDist > palmSize * 1.16f
    }

    private fun isThumbExtended(pts: List<TrackedPoint>, palmSize: Float): Boolean {
        val tipToIndexMcp = dist(pts[THUMB_TIP], pts[INDEX_MCP])
        val ipToPinkyMcp = dist(pts[THUMB_IP], pts[PINKY_MCP])
        val tipToPinkyMcp = dist(pts[THUMB_TIP], pts[PINKY_MCP])
        return tipToIndexMcp > palmSize * 0.58f && tipToPinkyMcp > ipToPinkyMcp * 1.08f
    }

    private fun dist(a: TrackedPoint, b: TrackedPoint): Float {
        val dx = a.x - b.x
        val dy = a.y - b.y
        return sqrt(dx * dx + dy * dy)
    }
}
