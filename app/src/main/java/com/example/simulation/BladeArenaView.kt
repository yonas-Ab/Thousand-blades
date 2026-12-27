package com.example.simulation

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.Choreographer
import android.view.View
import androidx.core.content.res.ResourcesCompat
import com.example.R

/**
 * Hardware-accelerated standalone Android View running a dedicated 60fps Choreographer render loop.
 * Shared seamlessly between the phone Solo mode and the external TV Presentation display!
 */
class BladeArenaView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs), Choreographer.FrameCallback {

    private val renderer = BladeArenaRenderer()
    private val watermarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(120, 0, 240, 255)
        textSize = 30f
        letterSpacing = 0.14f
        typeface = runCatching {
            ResourcesCompat.getFont(context, R.font.orbitron)
        }.getOrNull() ?: Typeface.MONOSPACE
    }
    private val subWatermarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(95, 234, 247, 255)
        textSize = 20f
        letterSpacing = 0.1f
        typeface = runCatching {
            ResourcesCompat.getFont(context, R.font.jetbrains_mono)
        }.getOrNull() ?: Typeface.MONOSPACE
    }

    var engine: BladeSimulationEngine? = null
    var stepPhysics: Boolean = false
    var showTvWatermark: Boolean = false

    private var isRunning = false
    private var lastFrameNanos = 0L

    init {
        setLayerType(LAYER_TYPE_HARDWARE, null)
        contentDescription = context.getString(R.string.cd_blade_arena)
    }

    fun startLoop() {
        if (isRunning) return
        isRunning = true
        lastFrameNanos = 0L
        Choreographer.getInstance().postFrameCallback(this)
    }

    fun stopLoop() {
        isRunning = false
        Choreographer.getInstance().removeFrameCallback(this)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        startLoop()
    }

    override fun onDetachedFromWindow() {
        stopLoop()
        super.onDetachedFromWindow()
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!isRunning) return
        val eng = engine
        if (eng != null && stepPhysics) {
            if (lastFrameNanos != 0L) {
                val dt = (frameTimeNanos - lastFrameNanos) / 1_000_000_000f
                eng.step(dt)
            }
            lastFrameNanos = frameTimeNanos
        }
        invalidate()
        Choreographer.getInstance().postFrameCallback(this)
    }

    override fun onDraw(canvas: Canvas) {
        val eng = engine ?: return
        renderer.draw(canvas, width.toFloat(), height.toFloat(), eng)

        if (showTvWatermark && width > 320) {
            val padX = width * 0.04f
            val padY = height * 0.065f
            watermarkPaint.textSize = (width.coerceAtMost(height) * 0.026f).coerceIn(18f, 36f)
            watermarkPaint.color = (eng.palette.primaryHex and 0x00FFFFFF) or (135 shl 24)
            canvas.drawText(eng.formation.displayName, padX, padY, watermarkPaint)
            subWatermarkPaint.textSize = watermarkPaint.textSize * 0.56f
            val label = if (eng.isGunMode) "GUN LOCK  //  ${eng.activeCount} BLADES" else "${eng.activeCount} BLADES  //  ${eng.currentFps} FPS"
            canvas.drawText(label, padX, padY + watermarkPaint.textSize * 0.9f, subWatermarkPaint)
        }
    }
}
