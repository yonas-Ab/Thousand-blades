package com.example.casting

import android.app.Activity
import android.app.Presentation
import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.DisplayMetrics
import android.util.Log
import android.view.Display
import android.view.WindowManager
import com.example.model.CastDisplayState
import com.example.simulation.BladeArenaView
import com.example.simulation.BladeSimulationEngine

/**
 * Pure offline dual-screen TV casting engine using Android DisplayManager + Presentation API.
 * Automatically projects the clean 1,000-blade arena onto any connected Miracast/Smart View/HDMI/USB-C display
 * while freeing the phone screen to operate as the camera hand-tracking deck.
 */
class TvDisplayManager(
    private val context: Context,
    private val engine: BladeSimulationEngine,
    private val onCastStateChanged: (CastDisplayState) -> Unit,
) : DisplayManager.DisplayListener {

    companion object {
        private const val TAG = "TvDisplayManager"
    }

    private val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var activityContext: Activity? = null
    private var activePresentation: TvBladePresentation? = null
    private var showWatermark: Boolean = false
    private var isRegistered = false

    fun attachActivity(activity: Activity) {
        activityContext = activity
        if (!isRegistered) {
            displayManager.registerDisplayListener(this, mainHandler)
            isRegistered = true
        }
        refreshDisplays()
    }

    fun detachActivity() {
        dismissPresentation()
        if (isRegistered) {
            runCatching { displayManager.unregisterDisplayListener(this) }
            isRegistered = false
        }
        activityContext = null
    }

    fun setWatermarkEnabled(enabled: Boolean) {
        showWatermark = enabled
        activePresentation?.arenaView?.showTvWatermark = enabled
    }

    fun refreshDisplays() {
        val presentationDisplays = displayManager.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)
            .filter { it.displayId != Display.DEFAULT_DISPLAY }

        val target = presentationDisplays.firstOrNull()
            ?: displayManager.displays.firstOrNull {
                it.displayId != Display.DEFAULT_DISPLAY &&
                    (it.flags and Display.FLAG_PRESENTATION != 0 || it.flags and Display.FLAG_PRIVATE == 0)
            }

        if (target == null) {
            dismissPresentation()
            onCastStateChanged(CastDisplayState(isConnected = false))
            return
        }

        if (activePresentation?.display?.displayId == target.displayId) {
            return
        }

        dismissPresentation()
        val act = activityContext ?: return

        runCatching {
            val presentation = TvBladePresentation(
                outerContext = act,
                display = target,
                engine = engine,
                showWatermark = showWatermark,
            )
            presentation.show()
            activePresentation = presentation

            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            target.getRealMetrics(metrics)
            onCastStateChanged(
                CastDisplayState(
                    isConnected = true,
                    displayId = target.displayId,
                    displayName = target.name.ifBlank { "External TV Display" },
                    widthPx = metrics.widthPixels,
                    heightPx = metrics.heightPixels,
                )
            )
        }.onFailure { err ->
            Log.w(TAG, "Unable to open TV Presentation on display ${target.displayId}: ${err.message}")
            onCastStateChanged(CastDisplayState(isConnected = false))
        }
    }

    fun openSystemCastSettings(ctx: Context) {
        val castIntent = Intent(Settings.ACTION_CAST_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val fallbackIntent = Intent(Settings.ACTION_DISPLAY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            ctx.startActivity(castIntent)
        }.onFailure {
            runCatching { ctx.startActivity(fallbackIntent) }
        }
    }

    private fun dismissPresentation() {
        runCatching { activePresentation?.dismiss() }
        activePresentation = null
    }

    override fun onDisplayAdded(displayId: Int) {
        refreshDisplays()
    }

    override fun onDisplayRemoved(displayId: Int) {
        if (activePresentation?.display?.displayId == displayId) {
            dismissPresentation()
        }
        refreshDisplays()
    }

    override fun onDisplayChanged(displayId: Int) {
        if (activePresentation?.display?.displayId == displayId) {
            refreshDisplays()
        }
    }
}

private class TvBladePresentation(
    outerContext: Context,
    display: Display,
    private val engine: BladeSimulationEngine,
    private val showWatermark: Boolean,
) : Presentation(outerContext, display) {

    var arenaView: BladeArenaView? = null
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val view = BladeArenaView(context).apply {
            engine = this@TvBladePresentation.engine
            stepPhysics = false // Phone Choreography drives physics smoothly in one place
            showTvWatermark = this@TvBladePresentation.showWatermark
        }
        arenaView = view
        setContentView(view)
    }

    override fun onStop() {
        arenaView?.stopLoop()
        super.onStop()
    }
}
