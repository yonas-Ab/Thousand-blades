package com.example.simulation

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import com.example.model.BladePalette
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Hardware-accelerated batched renderer for 1,000 neon cyberpunk holo-blades on void black.
 * Zero per-frame object allocations: all vertices, line trails, and colors reuse pooled primitive arrays.
 */
class BladeArenaRenderer {

    private val maxBlades = BladeSimulationEngine.MAX_BLADES

    // Pooled GPU draw buffers
    private val outerTrailLines = FloatArray(maxBlades * 4)
    private val hotTrailLines = FloatArray(maxBlades * 4)
    private val coreBladeLines = FloatArray(maxBlades * 4)
    private val bladeVertices = FloatArray(maxBlades * 12) // 2 triangles * 3 verts * (x,y)
    private val bladeColors = IntArray(maxBlades * 6)      // 2 triangles * 3 verts

    private val bgPaint = Paint(Paint.DITHER_FLAG)
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.4f
    }
    private val outerTrailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val hotTrailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val coreEdgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val meshPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val reticlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.6f
    }
    private val beamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val flashPaint = Paint()

    // Cached gradients so we only rebuild when viewport size or palette changes
    private var lastWidth = 0
    private var lastHeight = 0
    private var lastPalette: BladePalette? = null
    private var radialGlowShader: RadialGradient? = null
    private var floorFadeShader: LinearGradient? = null

    fun draw(canvas: Canvas, width: Float, height: Float, engine: BladeSimulationEngine) {
        if (width <= 1f || height <= 1f) return
        val wInt = width.toInt()
        val hInt = height.toInt()

        val palette = engine.palette
        if (wInt != lastWidth || hInt != lastHeight || palette != lastPalette) {
            lastWidth = wInt
            lastHeight = hInt
            lastPalette = palette
            rebuildShaders(width, height, palette)
        }

        // 1. Deep void-black backdrop + subtle atmospheric radial aura
        canvas.drawColor(0xFF030408.toInt())
        radialGlowShader?.let {
            bgPaint.shader = it
            canvas.drawRect(0f, 0f, width, height, bgPaint)
            bgPaint.shader = null
        }

        // 2. Subtle receding cyberpunk perspective grid floor
        drawPerspectiveGrid(canvas, width, height, palette, engine.simTime)

        val minDim = width.coerceAtMost(height)
        val unitScale = minDim * 0.45f
        val cx = width * 0.5f + engine.shakeX * minDim * 0.35f
        val cy = height * 0.5f + engine.shakeY * minDim * 0.35f
        val focal = 2.45f

        val trailFactor = engine.trailIntensity
        val glowFactor = engine.glowIntensity
        val primary = palette.primaryHex
        val secondary = palette.secondaryHex
        val tertiary = palette.tertiaryHex
        val core = palette.coreHex

        var count = 0
        var hotTrailCount = 0
        var gunMode = false
        var aimX = 0f
        var aimY = 0f
        var originX = 0f
        var originY = 0f
        var flashAlpha = 0f
        var time = 0f

        synchronized(engine.renderLock) {
            count = engine.activeCount.coerceIn(0, maxBlades)
            gunMode = engine.isGunMode
            aimX = engine.gunTargetX
            aimY = engine.gunTargetY
            originX = engine.gunOriginXOut
            originY = engine.gunOriginYOut
            flashAlpha = engine.flashAlpha
            time = engine.simTime

            // Fill batched geometry buffers under short lock (microseconds for 1,000 primitives)
            for (i in 0 until count) {
                val x = engine.px[i]
                val y = engine.py[i]
                val z = engine.pz[i]

                val denom = (focal + z).coerceAtLeast(0.65f)
                val pScale = focal / denom
                val sx = cx + x * unitScale * pScale
                val sy = cy + y * unitScale * pScale

                // Previous position for trail streak
                val px2 = engine.prev2X[i]
                val py2 = engine.prev2Y[i]
                val pz2 = engine.prev2Z[i]
                val denom2 = (focal + pz2).coerceAtLeast(0.65f)
                val pScale2 = focal / denom2
                val tsx = cx + px2 * unitScale * pScale2
                val tsy = cy + py2 * unitScale * pScale2

                // Direction vector from velocity (fallback to radial/upward if near rest)
                var dx = engine.vx[i]
                var dy = engine.vy[i]
                var vLen = sqrt(dx * dx + dy * dy)
                if (vLen < 0.08f) {
                    dx = sx - cx
                    dy = sy - cy
                    vLen = sqrt(dx * dx + dy * dy)
                    if (vLen < 1f) {
                        dx = 0f
                        dy = -1f
                        vLen = 1f
                    }
                }
                val nx = dx / vLen
                val ny = dy / vLen
                val perpX = -ny
                val perpY = nx

                val depthFade = ((1.35f - z * 0.45f).coerceIn(0.32f, 1.0f))
                val bladeLen = (11f + engine.heat[i] * 7f + (vLen * 0.85f).coerceAtMost(9f)) *
                    engine.scale[i] * pScale * (minDim / 960f).coerceIn(0.65f, 1.85f)
                val halfWidth = bladeLen * 0.19f

                // Trail segments (outer cyan glow)
                val lIdx = i * 4
                val stretch = 1f + trailFactor * 1.45f
                outerTrailLines[lIdx] = sx
                outerTrailLines[lIdx + 1] = sy
                outerTrailLines[lIdx + 2] = sx + (tsx - sx) * stretch
                outerTrailLines[lIdx + 3] = sy + (tsy - sy) * stretch

                // Hot streaks for fast-moving/attacking blades
                val h = engine.heat[i]
                if (h > 0.35f || vLen > 2.4f) {
                    val hIdx = hotTrailCount * 4
                    hotTrailLines[hIdx] = sx
                    hotTrailLines[hIdx + 1] = sy
                    hotTrailLines[hIdx + 2] = sx + (tsx - sx) * (stretch * 1.4f)
                    hotTrailLines[hIdx + 3] = sy + (tsy - sy) * (stretch * 1.4f)
                    hotTrailCount++
                }

                // Tapered diamond blade tip & tail for crisp inner core line
                val tipX = sx + nx * bladeLen
                val tipY = sy + ny * bladeLen
                val tailX = sx - nx * bladeLen * 0.72f
                val tailY = sy - ny * bladeLen * 0.72f
                val leftX = sx + perpX * halfWidth
                val leftY = sy + perpY * halfWidth
                val rightX = sx - perpX * halfWidth
                val rightY = sy - perpY * halfWidth

                coreBladeLines[lIdx] = tailX
                coreBladeLines[lIdx + 1] = tailY
                coreBladeLines[lIdx + 2] = tipX
                coreBladeLines[lIdx + 3] = tipY

                // Two triangles forming sharp diamond cyber-blade silhouette in vertex mesh
                val vIdx = i * 12
                // Tri 1: tip, left, tail
                bladeVertices[vIdx] = tipX
                bladeVertices[vIdx + 1] = tipY
                bladeVertices[vIdx + 2] = leftX
                bladeVertices[vIdx + 3] = leftY
                bladeVertices[vIdx + 4] = tailX
                bladeVertices[vIdx + 5] = tailY
                // Tri 2: tip, tail, right
                bladeVertices[vIdx + 6] = tipX
                bladeVertices[vIdx + 7] = tipY
                bladeVertices[vIdx + 8] = tailX
                bladeVertices[vIdx + 9] = tailY
                bladeVertices[vIdx + 10] = rightX
                bladeVertices[vIdx + 11] = rightY

                // Dynamic color blend: cyan/primary -> violet -> hot magenta on strike heat
                val tVal = engine.tint[i]
                val baseColor = when {
                    tVal < 0.5f -> lerpColor(primary, tertiary, tVal * 2f)
                    else -> lerpColor(tertiary, secondary, (tVal - 0.5f) * 2f)
                }
                val hotColor = lerpColor(baseColor, secondary, (h * 0.85f).coerceIn(0f, 1f))
                val tipColor = lerpColor(hotColor, core, (0.35f + h * 0.55f).coerceIn(0f, 1f))

                val alphaTip = (255 * depthFade).toInt().coerceIn(85, 255)
                val alphaWing = (210 * depthFade).toInt().coerceIn(60, 235)
                val alphaTail = (115 * depthFade).toInt().coerceIn(28, 165)

                val cTip = withAlpha(tipColor, alphaTip)
                val cWing = withAlpha(hotColor, alphaWing)
                val cTail = withAlpha(baseColor, alphaTail)

                val cIdx = i * 6
                bladeColors[cIdx] = cTip
                bladeColors[cIdx + 1] = cWing
                bladeColors[cIdx + 2] = cTail
                bladeColors[cIdx + 3] = cTip
                bladeColors[cIdx + 4] = cTail
                bladeColors[cIdx + 5] = cWing
            }

            // 3. Shockwave rings
            for (i in 0 until BladeSimulationEngine.MAX_SHOCKWAVES) {
                val alpha = engine.swAlpha[i]
                if (alpha > 0.01f) {
                    val rx = cx + engine.swX[i] * unitScale
                    val ry = cy + engine.swY[i] * unitScale
                    val rad = engine.swR[i] * unitScale
                    val col = if (engine.swHot[i]) secondary else primary
                    ringPaint.color = withAlpha(col, (alpha * 180f * glowFactor).toInt().coerceIn(0, 220))
                    ringPaint.strokeWidth = (6f * alpha + 1.5f) * (minDim / 960f).coerceIn(0.8f, 1.8f)
                    canvas.drawCircle(rx, ry, rad, ringPaint)
                }
            }

            // 4. Hand anchor glow nodes (so user feels immediate physical connection to hands!)
            if (engine.showHandAnchors) {
                for (hIdx in 0 until BladeSimulationEngine.MAX_HAND_ANCHORS) {
                    if (engine.anchorActive[hIdx]) {
                        val hx = cx + engine.anchorX[hIdx] * unitScale
                        val hy = cy + engine.anchorY[hIdx] * unitScale
                        val pulse = 1f + 0.16f * sin(time * 8f + hIdx * 1.5f)
                        val col = if (engine.anchorIsGun[hIdx]) secondary else primary
                        ringPaint.color = withAlpha(col, 150)
                        ringPaint.strokeWidth = 2.6f
                        canvas.drawCircle(hx, hy, 22f * pulse * (minDim / 960f).coerceIn(0.75f, 1.5f), ringPaint)
                        ringPaint.color = withAlpha(core, 190)
                        ringPaint.strokeWidth = 1.5f
                        canvas.drawCircle(hx, hy, 7f * (minDim / 960f).coerceIn(0.75f, 1.5f), ringPaint)
                    }
                }
            }
        }

        val scaleStroke = (minDim / 960f).coerceIn(0.7f, 1.9f)

        // 5. Batched outer bloom motion trails
        if (trailFactor > 0.04f && count > 0) {
            outerTrailPaint.color = withAlpha(primary, (92f * trailFactor * glowFactor).toInt().coerceIn(10, 150))
            outerTrailPaint.strokeWidth = 4.2f * scaleStroke
            canvas.drawLines(outerTrailLines, 0, count * 4, outerTrailPaint)
        }

        // 6. Hot magenta/secondary attack streaks
        if (hotTrailCount > 0 && trailFactor > 0.04f) {
            hotTrailPaint.color = withAlpha(secondary, (165f * glowFactor).toInt().coerceIn(30, 225))
            hotTrailPaint.strokeWidth = 5.4f * scaleStroke
            canvas.drawLines(hotTrailLines, 0, hotTrailCount * 4, hotTrailPaint)
        }

        // 7. Single-draw-call GPU mesh for all 1,000 tapered diamond blades!
        if (count > 0) {
            canvas.drawVertices(
                Canvas.VertexMode.TRIANGLES,
                count * 12,
                bladeVertices,
                0,
                null,
                0,
                bladeColors,
                0,
                null,
                0,
                0,
                meshPaint,
            )

            // 8. Crisp white-hot inner edge highlights
            coreEdgePaint.color = withAlpha(core, (185f * glowFactor).toInt().coerceIn(60, 235))
            coreEdgePaint.strokeWidth = 1.35f * scaleStroke
            canvas.drawLines(coreBladeLines, 0, count * 4, coreEdgePaint)
        }

        // 9. Finger-Gun holographic laser sight + pulsing diamond target reticle
        if (gunMode) {
            drawGunReticle(
                canvas = canvas,
                originPx = cx + originX * unitScale,
                originPy = cy + originY * unitScale,
                targetPx = cx + aimX * unitScale,
                targetPy = cy + aimY * unitScale,
                color = secondary,
                coreColor = core,
                time = time,
                scale = scaleStroke,
            )
        }

        // 10. Attack flash vignette
        if (flashAlpha > 0.01f) {
            flashPaint.color = withAlpha(secondary, (flashAlpha * 95f).toInt().coerceIn(0, 80))
            canvas.drawRect(0f, 0f, width, height, flashPaint)
        }
    }

    private fun drawPerspectiveGrid(
        canvas: Canvas,
        width: Float,
        height: Float,
        palette: BladePalette,
        time: Float,
    ) {
        val horizonY = height * 0.60f
        gridPaint.shader = floorFadeShader
        gridPaint.color = withAlpha(palette.gridHex, 78)

        // Perspective radiating depth lines
        val lines = 12
        for (i in -lines..lines) {
            val topX = width * 0.5f + i * (width * 0.032f)
            val botX = width * 0.5f + i * (width * 0.145f)
            canvas.drawLine(topX, horizonY, botX, height, gridPaint)
        }

        // Scrolling horizontal cyber-grid rings
        val rows = 9
        val scroll = (time * 0.55f) % 1f
        for (r in 0 until rows) {
            val t = (r + scroll) / rows.toFloat()
            val p = t * t
            val y = horizonY + p * (height - horizonY)
            canvas.drawLine(0f, y, width, y, gridPaint)
        }
        gridPaint.shader = null
    }

    private fun drawGunReticle(
        canvas: Canvas,
        originPx: Float,
        originPy: Float,
        targetPx: Float,
        targetPy: Float,
        color: Int,
        coreColor: Int,
        time: Float,
        scale: Float,
    ) {
        // Outer glow laser beam from hand to aim reticle
        beamPaint.color = withAlpha(color, 110)
        beamPaint.strokeWidth = 6f * scale
        canvas.drawLine(originPx, originPy, targetPx, targetPy, beamPaint)

        beamPaint.color = withAlpha(coreColor, 220)
        beamPaint.strokeWidth = 1.6f * scale
        canvas.drawLine(originPx, originPy, targetPx, targetPy, beamPaint)

        // Rotating crosshair reticle at target
        val radius = (28f + 5f * sin(time * 9f)) * scale
        reticlePaint.color = withAlpha(color, 235)
        reticlePaint.strokeWidth = 2.6f * scale
        canvas.drawCircle(targetPx, targetPy, radius, reticlePaint)

        val inner = radius * 0.45f
        val rot = time * 2.4f
        val ca = cos(rot)
        val sa = sin(rot)
        for (k in 0 until 4) {
            val angle = rot + k * 1.5707963f
            val dx = cos(angle)
            val dy = sin(angle)
            canvas.drawLine(
                targetPx + dx * (radius * 0.65f),
                targetPy + dy * (radius * 0.65f),
                targetPx + dx * (radius * 1.38f),
                targetPy + dy * (radius * 1.38f),
                reticlePaint,
            )
        }
        reticlePaint.color = withAlpha(coreColor, 245)
        reticlePaint.strokeWidth = 2f * scale
        canvas.drawLine(targetPx - ca * inner, targetPy - sa * inner, targetPx + ca * inner, targetPy + sa * inner, reticlePaint)
        canvas.drawLine(targetPx + sa * inner, targetPy - ca * inner, targetPx - sa * inner, targetPy + ca * inner, reticlePaint)
    }

    private fun rebuildShaders(width: Float, height: Float, palette: BladePalette) {
        radialGlowShader = RadialGradient(
            width * 0.5f,
            height * 0.48f,
            width.coerceAtLeast(height) * 0.72f,
            intArrayOf(
                withAlpha(palette.tertiaryHex, 46),
                withAlpha(palette.primaryHex, 24),
                0xFF030408.toInt(),
            ),
            floatArrayOf(0f, 0.36f, 1f),
            Shader.TileMode.CLAMP,
        )
        floorFadeShader = LinearGradient(
            0f,
            height * 0.58f,
            0f,
            height,
            intArrayOf(0x00000000, withAlpha(palette.gridHex, 115)),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP,
        )
    }

    private fun withAlpha(color: Int, alpha: Int): Int {
        return (alpha.coerceIn(0, 255) shl 24) or (color and 0x00FFFFFF)
    }

    private fun lerpColor(c1: Int, c2: Int, t: Float): Int {
        val f = t.coerceIn(0f, 1f)
        val r1 = Color.red(c1); val g1 = Color.green(c1); val b1 = Color.blue(c1)
        val r2 = Color.red(c2); val g2 = Color.green(c2); val b2 = Color.blue(c2)
        val r = (r1 + (r2 - r1) * f).toInt().coerceIn(0, 255)
        val g = (g1 + (g2 - g1) * f).toInt().coerceIn(0, 255)
        val b = (b1 + (b2 - b1) * f).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }
}
