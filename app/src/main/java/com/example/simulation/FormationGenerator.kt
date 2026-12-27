package com.example.simulation

import com.example.model.BladeFormation
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure math 3D target coordinate generator for all 7 KiloBlade structures.
 * Writes directly into pre-allocated Structure-of-Arrays (SoA) buffers to avoid GC allocations.
 */
object FormationGenerator {

    private const val GOLDEN_ANGLE = 2.3999632f // PI * (3 - sqrt(5))
    private const val TWO_PI = (PI * 2.0).toFloat()

    /**
     * Generates target (tx, ty, tz) in normalized world space (roughly [-1.2, 1.2])
     * and preferred local color tint weight (0 = primary cyan, 1 = secondary magenta/violet).
     */
    fun computeTargets(
        formation: BladeFormation,
        count: Int,
        time: Float,
        centerX: Float,
        centerY: Float,
        secondHandActive: Boolean,
        secondHandX: Float,
        secondHandY: Float,
        aimYaw: Float,
        aimPitch: Float,
        outTx: FloatArray,
        outTy: FloatArray,
        outTz: FloatArray,
        outTint: FloatArray,
    ) {
        when (formation) {
            BladeFormation.HALO -> fillHalo(count, time, centerX, centerY, aimYaw, aimPitch, outTx, outTy, outTz, outTint)
            BladeFormation.SHIELD_DOME -> fillDome(count, time, centerX, centerY, outTx, outTy, outTz, outTint)
            BladeFormation.VORTEX -> fillVortex(count, time, centerX, centerY, outTx, outTy, outTz, outTint)
            BladeFormation.SPEAR_VOLLEY -> fillSpearVolley(count, time, centerX, centerY, aimYaw, aimPitch, outTx, outTy, outTz, outTint)
            BladeFormation.RAZOR_WALL -> fillRazorWall(count, time, centerX, centerY, outTx, outTy, outTz, outTint)
            BladeFormation.SPHERE -> fillSphere(
                count, time, centerX, centerY, secondHandActive, secondHandX, secondHandY, outTx, outTy, outTz, outTint
            )
            BladeFormation.COLOSSAL_SWORD -> fillColossalSword(
                count, time, centerX, centerY, aimYaw, aimPitch, outTx, outTy, outTz, outTint
            )
        }
    }

    private fun fillHalo(
        count: Int,
        time: Float,
        cx: Float,
        cy: Float,
        aimYaw: Float,
        aimPitch: Float,
        outTx: FloatArray,
        outTy: FloatArray,
        outTz: FloatArray,
        outTint: FloatArray,
    ) {
        val ring1End = (count * 0.42f).toInt()
        val ring2End = (count * 0.76f).toInt()
        val cosTilt = cos(aimPitch * 0.45f)
        val sinTilt = sin(aimPitch * 0.45f)

        for (i in 0 until count) {
            val rx: Float
            val ry: Float
            val rz: Float
            when {
                i < ring1End -> {
                    val t = i.toFloat() / ring1End
                    val angle = t * TWO_PI + time * 0.85f
                    val petal = 1f + 0.14f * sin(angle * 8f - time * 1.6f)
                    val radius = 0.68f * petal
                    rx = cos(angle) * radius
                    ry = sin(angle) * radius * 0.92f
                    rz = sin(angle * 4f + time) * 0.10f
                    outTint[i] = 0.12f + 0.25f * absWave(angle * 4f)
                }
                i < ring2End -> {
                    val t = (i - ring1End).toFloat() / (ring2End - ring1End)
                    val angle = t * TWO_PI - time * 1.15f
                    val lotus = 1f + 0.22f * cos(angle * 6f + time * 1.2f)
                    val radius = 0.44f * lotus
                    rx = cos(angle) * radius
                    ry = sin(angle) * radius
                    rz = 0.18f * cos(angle * 3f - time * 1.4f)
                    outTint[i] = 0.45f + 0.25f * absWave(angle * 3f)
                }
                else -> {
                    val t = (i - ring2End).toFloat() / (count - ring2End).coerceAtLeast(1)
                    val angle = t * TWO_PI + time * 1.65f
                    val radius = 0.96f + 0.08f * sin(angle * 12f + time * 2f)
                    rx = cos(angle) * radius
                    ry = sin(angle) * radius * 0.40f
                    rz = sin(angle) * radius * 0.72f
                    outTint[i] = 0.82f
                }
            }
            val yr = rx * cos(aimYaw * 0.4f) - rz * sin(aimYaw * 0.4f)
            val zr = rx * sin(aimYaw * 0.4f) + rz * cos(aimYaw * 0.4f)
            val y2 = ry * cosTilt - zr * sinTilt
            val z2 = ry * sinTilt + zr * cosTilt
            outTx[i] = cx + yr
            outTy[i] = cy + y2
            outTz[i] = z2
        }
    }

    private fun fillDome(
        count: Int,
        time: Float,
        cx: Float,
        cy: Float,
        outTx: FloatArray,
        outTy: FloatArray,
        outTz: FloatArray,
        outTint: FloatArray,
    ) {
        val breathe = 1f + 0.045f * sin(time * 2.2f)
        val radius = 0.76f * breathe
        val spin = time * 0.55f
        val cosS = cos(spin)
        val sinS = sin(spin)

        for (i in 0 until count) {
            val frac = (i + 0.5f) / count.toFloat()
            // Hemisphere slightly deeper than half-sphere for full Aegis coverage
            val yUnit = 1f - 1.75f * frac
            val ringR = sqrt((1f - yUnit * yUnit).coerceAtLeast(0f))
            val theta = GOLDEN_ANGLE * i
            val px = cos(theta) * ringR * radius
            val pz = sin(theta) * ringR * radius
            val py = yUnit * radius * 0.88f

            val rx = px * cosS - pz * sinS
            val rz = px * sinS + pz * cosS
            // Subtle hexagonal ripple wave
            val wave = 1f + 0.04f * sin(ryDistance(rx, py) * 10f - time * 3.8f)

            outTx[i] = cx + rx * wave
            outTy[i] = cy - py * wave + 0.04f
            outTz[i] = rz * wave
            outTint[i] = ((1f - frac) * 0.65f).coerceIn(0f, 1f)
        }
    }

    private fun fillVortex(
        count: Int,
        time: Float,
        cx: Float,
        cy: Float,
        outTx: FloatArray,
        outTy: FloatArray,
        outTz: FloatArray,
        outTint: FloatArray,
    ) {
        for (i in 0 until count) {
            val h = i.toFloat() / count.toFloat() // 0 = bottom tip, 1 = top wide crown
            val y = 0.92f - h * 1.84f
            val baseR = 0.12f + 0.86f * h.pow(1.22f)
            val spiralSpeed = 2.6f + (1f - h) * 3.4f
            val angle = h * 26f + i * 0.08f + time * spiralSpeed
            val wobble = 0.06f * sin(time * 2.5f + h * 7f)
            val layerOffset = ((i % 7) - 3) * 0.018f
            val r = baseR + layerOffset

            outTx[i] = cx + cos(angle) * r + wobble
            outTy[i] = cy + y
            outTz[i] = sin(angle) * r
            outTint[i] = (0.15f + (1f - h) * 0.72f).coerceIn(0f, 1f)
        }
    }

    private fun fillSpearVolley(
        count: Int,
        time: Float,
        cx: Float,
        cy: Float,
        aimYaw: Float,
        aimPitch: Float,
        outTx: FloatArray,
        outTy: FloatArray,
        outTz: FloatArray,
        outTint: FloatArray,
    ) {
        // Phalanx of glowing rail-lances arranged in concentric arcs facing the viewer/target
        val ringCount = 5
        val cosY = cos(aimYaw * 0.55f)
        val sinY = sin(aimYaw * 0.55f)
        val cosP = cos(aimPitch * 0.45f)
        val sinP = sin(aimPitch * 0.45f)

        for (i in 0 until count) {
            val ring = i % ringCount
            val idxInRing = i / ringCount
            val totalInRing = (count / ringCount).coerceAtLeast(1)
            val angle = (idxInRing.toFloat() / totalInRing) * TWO_PI + time * (0.25f + ring * 0.06f) * (if (ring % 2 == 0) 1f else -1f)
            val r = 0.24f + ring * 0.16f + 0.03f * sin(time * 3f + i * 0.2f)
            val localX = cos(angle) * r * 1.18f
            val localY = sin(angle) * r * 0.85f
            val localZ = -0.35f + ring * 0.20f + 0.08f * sin(time * 5f + idxInRing * 0.4f)

            val x1 = localX * cosY - localZ * sinY
            val z1 = localX * sinY + localZ * cosY
            val y2 = localY * cosP - z1 * sinP
            val z2 = localY * sinP + z1 * cosP

            outTx[i] = cx + x1
            outTy[i] = cy + y2
            outTz[i] = z2
            outTint[i] = (ring.toFloat() / ringCount) * 0.8f
        }
    }

    private fun fillRazorWall(
        count: Int,
        time: Float,
        cx: Float,
        cy: Float,
        outTx: FloatArray,
        outTy: FloatArray,
        outTz: FloatArray,
        outTint: FloatArray,
    ) {
        val cols = 50
        val rows = (count / cols).coerceAtLeast(1)
        for (i in 0 until count) {
            val c = i % cols
            val r = i / cols
            val u = (c.toFloat() / (cols - 1)) * 2f - 1f // -1..1
            val v = (r.toFloat() / rows.coerceAtLeast(1)) * 2f - 1f // -1..1

            val wave = sin(u * 3.8f + time * 2.8f) * 0.16f + cos(v * 3.0f - time * 2.1f) * 0.09f
            val curveZ = (u * u) * 0.45f - 0.18f + wave * 0.9f
            val crest = if (v < -0.55f) (-0.55f - v) * 0.65f else 0f

            outTx[i] = cx * 0.4f + u * 1.15f
            outTy[i] = cy * 0.4f + v * 0.68f + wave * 0.6f
            outTz[i] = curveZ + crest
            outTint[i] = (0.5f + 0.5f * sin(u * 3f + time * 2.4f)).coerceIn(0f, 1f) * 0.78f
        }
    }

    private fun fillSphere(
        count: Int,
        time: Float,
        cx: Float,
        cy: Float,
        secondHandActive: Boolean,
        secondHandX: Float,
        secondHandY: Float,
        outTx: FloatArray,
        outTy: FloatArray,
        outTz: FloatArray,
        outTint: FloatArray,
    ) {
        val spin = time * 1.25f
        val cosS = cos(spin)
        val sinS = sin(spin)

        if (secondHandActive) {
            val half = count / 2
            val rOrb = 0.36f + 0.03f * sin(time * 4f)
            for (i in 0 until count) {
                val isFirst = i < half
                val localIdx = if (isFirst) i else i - half
                val total = if (isFirst) half else (count - half)
                val ox = if (isFirst) cx else secondHandX
                val oy = if (isFirst) cy else secondHandY

                val yUnit = 1f - 2f * ((localIdx + 0.5f) / total.toFloat())
                val rr = sqrt((1f - yUnit * yUnit).coerceAtLeast(0f))
                val theta = GOLDEN_ANGLE * localIdx
                val px = cos(theta) * rr * rOrb
                val pz = sin(theta) * rr * rOrb
                val py = yUnit * rOrb

                val dir = if (isFirst) 1f else -1f
                val rx = px * cos(spin * dir) - pz * sin(spin * dir)
                val rz = px * sin(spin * dir) + pz * cos(spin * dir)
                outTx[i] = ox + rx
                outTy[i] = oy + py
                outTz[i] = rz
                outTint[i] = if (isFirst) 0.14f else 0.85f
            }
        } else {
            // Core dense sphere + outer orbiting meridian shell
            val coreEnd = (count * 0.62f).toInt()
            val outerR = 0.62f + 0.04f * sin(time * 3.1f)
            val coreR = 0.30f + 0.03f * cos(time * 4.2f)
            for (i in 0 until count) {
                val isCore = i < coreEnd
                val localIdx = if (isCore) i else i - coreEnd
                val total = if (isCore) coreEnd else (count - coreEnd)
                val r = if (isCore) coreR else outerR
                val yUnit = 1f - 2f * ((localIdx + 0.5f) / total.toFloat())
                val rr = sqrt((1f - yUnit * yUnit).coerceAtLeast(0f))
                val theta = GOLDEN_ANGLE * localIdx
                val px = cos(theta) * rr * r
                val pz = sin(theta) * rr * r
                val py = yUnit * r
                val rx = if (isCore) px * cosS + pz * sinS else px * cosS - pz * sinS
                val rz = if (isCore) -px * sinS + pz * cosS else px * sinS + pz * cosS

                outTx[i] = cx + rx
                outTy[i] = cy + py
                outTz[i] = rz
                outTint[i] = if (isCore) 0.72f else 0.15f
            }
        }
    }

    /**
     * Assembles ALL 1,000 individual micro-blades into one unmistakable giant cyber greatsword:
     * pommel, grip hilt, flared crossguard, bevelled main blade with glowing central fuller, razor tip!
     */
    private fun fillColossalSword(
        count: Int,
        time: Float,
        cx: Float,
        cy: Float,
        aimYaw: Float,
        aimPitch: Float,
        outTx: FloatArray,
        outTy: FloatArray,
        outTz: FloatArray,
        outTint: FloatArray,
    ) {
        val bladeEnd = (count * 0.68f).toInt()
        val guardEnd = (count * 0.86f).toInt()
        val hiltEnd = (count * 0.95f).toInt()

        val hoverBob = sin(time * 2.1f) * 0.04f
        val rollAngle = aimYaw * 0.72f + sin(time * 1.1f) * 0.08f
        val cosR = cos(rollAngle)
        val sinR = sin(rollAngle)
        val cosP = cos(aimPitch * 0.35f)
        val sinP = sin(aimPitch * 0.35f)

        for (i in 0 until count) {
            val lx: Float
            val ly: Float
            val lz: Float
            val tint: Float

            when {
                i < bladeEnd -> {
                    // Main broadsword body: y from -1.06 (tip) to +0.34 (crossguard)
                    val u = i.toFloat() / bladeEnd.toFloat()
                    // Deterministic pseudo-random spread across blade width
                    val h1 = fract(sin(i * 12.9898f) * 43758.5453f)
                    val h2 = fract(sin(i * 78.233f) * 19341.123f)
                    val y = 0.34f - u * 1.42f
                    // Wide bevel near guard, dramatic taper into razor point at tip
                    val widthEnvelope = when {
                        u < 0.72f -> 0.165f + 0.025f * (1f - u)
                        else -> {
                            val tipT = (u - 0.72f) / 0.28f
                            0.165f * (1f - tipT * tipT)
                        }
                    }
                    // Concentrate blades along outer edges and glowing central fuller
                    val band = i % 5
                    val x = when (band) {
                        0 -> -widthEnvelope
                        1 -> widthEnvelope
                        2 -> (h1 * 2f - 1f) * widthEnvelope * 0.28f
                        else -> (h1 * 2f - 1f) * widthEnvelope * 0.92f
                    }
                    val z = (1f - kotlin.math.abs(x / widthEnvelope.coerceAtLeast(0.01f))) * 0.075f * (if (h2 > 0.5f) 1f else -1f)
                    lx = x
                    ly = y
                    lz = z
                    tint = if (band == 2) 0.92f else (if (u > 0.78f) 0.85f else 0.12f)
                }
                i < guardEnd -> {
                    // Swept twin-wing cyberpunk crossguard
                    val u = (i - bladeEnd).toFloat() / (guardEnd - bladeEnd).coerceAtLeast(1)
                    val side = if (i % 2 == 0) 1f else -1f
                    val t = (u * 2f - 1f) * 0.5f + 0.5f // 0..1 from center to wingtip
                    val span = 0.44f
                    lx = side * (0.04f + t * span)
                    ly = 0.35f - t * 0.14f + sin(t * PI).toFloat() * 0.04f + (((i % 5) - 2) * 0.016f)
                    lz = ((i % 3) - 1) * 0.032f
                    tint = 0.88f
                }
                i < hiltEnd -> {
                    // Braided cyber grip handle
                    val u = (i - guardEnd).toFloat() / (hiltEnd - guardEnd).coerceAtLeast(1)
                    val angle = u * TWO_PI * 5f + time * 1.4f
                    lx = cos(angle) * 0.048f
                    ly = 0.39f + u * 0.36f
                    lz = sin(angle) * 0.048f
                    tint = 0.62f
                }
                else -> {
                    // Floating diamond pommel crystal
                    val u = (i - hiltEnd).toFloat() / (count - hiltEnd).coerceAtLeast(1)
                    val yUnit = 1f - 2f * u
                    val rr = (1f - kotlin.math.abs(yUnit)) * 0.085f
                    val theta = GOLDEN_ANGLE * i + time * 2f
                    lx = cos(theta) * rr
                    ly = 0.84f + yUnit * 0.11f
                    lz = sin(theta) * rr
                    tint = 0.95f
                }
            }

            // Rotate in screen plane and gentle depth tilt
            val rx = lx * cosR - ly * sinR
            val ry = lx * sinR + ly * cosR
            val ry2 = ry * cosP - lz * sinP
            val rz2 = ry * sinP + lz * cosP

            outTx[i] = cx + rx
            outTy[i] = cy + ry2 + hoverBob
            outTz[i] = rz2
            outTint[i] = tint
        }
    }

    private fun absWave(v: Float): Float = (0.5f + 0.5f * sin(v))

    private fun ryDistance(x: Float, y: Float): Float = sqrt(x * x + y * y)

    private fun fract(x: Float): Float = x - kotlin.math.floor(x)

    @Suppress("unused")
    private fun unusedSafeAcos(v: Float): Float = acos(v.coerceIn(-1f, 1f))
}
