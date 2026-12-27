package com.example.tracking

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import android.util.Log
import androidx.camera.core.ImageProxy
import com.example.model.HandTrackingFrame
import com.example.model.TrackedPoint
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 100% Offline MediaPipe HandLandmarker wrapper using bundled assets/hand_landmarker.task.
 * Attempts GPU acceleration first and falls back cleanly to CPU if unavailable on the device.
 */
class HandTrackerManager(
    private val context: Context,
    private val onTrackingFrame: (HandTrackingFrame, Boolean) -> Unit,
    private val onStatusChanged: (ready: Boolean, delegate: String, error: String?) -> Unit,
) {
    companion object {
        private const val TAG = "HandTrackerManager"
        private const val MODEL_ASSET_PATH = "hand_landmarker.task"
    }

    private var handLandmarker: HandLandmarker? = null
    private val classifier = GestureClassifier()
    private val isClosing = AtomicBoolean(false)
    private val isInitialized = AtomicBoolean(false)

    @Volatile var mirrorHorizontal: Boolean = true
    @Volatile private var activeDelegateName: String = "CPU"
    @Volatile private var lastSendTimestampMs: Long = 0L

    // Per-hand smoothing filters so 21-point overlays look buttery smooth
    private val landmarkFilters = Array(2) {
        Array(21) { Point2DOneEuroFilter(minCutoff = 1.9f, beta = 0.16f) }
    }

    fun initializeAsync(executor: java.util.concurrent.Executor) {
        if (isInitialized.get()) return
        executor.execute {
            if (isClosing.get() || isInitialized.get()) return@execute
            val created = tryCreate(Delegate.GPU) ?: tryCreate(Delegate.CPU)
            if (created != null) {
                handLandmarker = created.first
                activeDelegateName = created.second
                isInitialized.set(true)
                onStatusChanged(true, activeDelegateName, null)
            } else {
                onStatusChanged(false, "OFFLINE", "Hand model could not initialize. Use touch controls.")
            }
        }
    }

    private fun tryCreate(delegate: Delegate): Pair<HandLandmarker, String>? {
        return runCatching {
            val baseOptions = BaseOptions.builder()
                .setModelAssetPath(MODEL_ASSET_PATH)
                .setDelegate(delegate)
                .build()

            val options = HandLandmarker.HandLandmarkerOptions.builder()
                .setBaseOptions(baseOptions)
                .setMinHandDetectionConfidence(0.48f)
                .setMinHandPresenceConfidence(0.48f)
                .setMinTrackingConfidence(0.45f)
                .setNumHands(2)
                .setRunningMode(RunningMode.LIVE_STREAM)
                .setResultListener(this::handleResult)
                .setErrorListener { error ->
                    Log.w(TAG, "MediaPipe runtime error: ${error.message}")
                }
                .build()

            val landmarker = HandLandmarker.createFromOptions(context, options)
            landmarker to (if (delegate == Delegate.GPU) "GPU" else "CPU")
        }.onFailure { err ->
            Log.w(TAG, "Failed to init HandLandmarker with $delegate: ${err.message}")
        }.getOrNull()
    }

    fun processImageProxy(imageProxy: ImageProxy, isFrontCamera: Boolean) {
        val landmarker = handLandmarker
        if (landmarker == null || isClosing.get()) {
            imageProxy.close()
            return
        }

        val frameTimeMs = SystemClock.uptimeMillis()
        // Prevent duplicate/non-monotonic timestamps rejected by MediaPipe LIVE_STREAM
        if (frameTimeMs <= lastSendTimestampMs) {
            imageProxy.close()
            return
        }
        lastSendTimestampMs = frameTimeMs

        try {
            val rawBitmap = imageProxy.toBitmap()
            val rotationDegrees = imageProxy.imageInfo.rotationDegrees
            val matrix = Matrix().apply {
                if (rotationDegrees != 0) {
                    postRotate(rotationDegrees.toFloat())
                }
                if (isFrontCamera && mirrorHorizontal) {
                    postScale(-1f, 1f)
                }
            }

            val rotatedBitmap = if (rotationDegrees != 0 || (isFrontCamera && mirrorHorizontal)) {
                Bitmap.createBitmap(
                    rawBitmap,
                    0,
                    0,
                    rawBitmap.width,
                    rawBitmap.height,
                    matrix,
                    true,
                )
            } else {
                rawBitmap
            }

            val mpImage = BitmapImageBuilder(rotatedBitmap).build()
            landmarker.detectAsync(mpImage, frameTimeMs)
        } catch (t: Throwable) {
            Log.w(TAG, "Frame analysis skipped: ${t.message}")
        } finally {
            imageProxy.close()
        }
    }

    private fun handleResult(result: HandLandmarkerResult, input: com.google.mediapipe.framework.image.MPImage) {
        if (isClosing.get()) return
        val nowMs = SystemClock.uptimeMillis()
        val inferenceMs = (nowMs - result.timestampMs()).toInt().coerceIn(0, 999)
        val tsSec = result.timestampMs() / 1000.0

        val allLandmarks = result.landmarks()
        val allHandedness = result.handedness()

        val smoothedHands = ArrayList<Pair<List<TrackedPoint>, Boolean>>(allLandmarks.size)

        for (hIdx in allLandmarks.indices) {
            if (hIdx >= 2) break
            val rawPts = allLandmarks[hIdx]
            val filterRow = landmarkFilters[hIdx]
            val pts = ArrayList<TrackedPoint>(rawPts.size)
            for (pIdx in rawPts.indices) {
                val lp = rawPts[pIdx]
                val (sx, sy) = filterRow[pIdx].filter(lp.x(), lp.y(), tsSec)
                pts.add(TrackedPoint(x = sx, y = sy, z = lp.z()))
            }
            val label = allHandedness.getOrNull(hIdx)?.firstOrNull()?.categoryName() ?: "Right"
            smoothedHands.add(pts to label.equals("Right", ignoreCase = true))
        }

        // Reset inactive hand filters so re-entry snaps instantly
        for (hIdx in allLandmarks.size until 2) {
            landmarkFilters[hIdx].forEach { it.reset() }
        }

        val classification = classifier.classify(smoothedHands, nowMs)
        val frame = HandTrackingFrame(
            hands = classification.hands,
            primaryGesture = classification.stableGesture,
            isGunAiming = classification.isGunAiming,
            gunAimX = classification.gunAimX,
            gunAimY = classification.gunAimY,
            firePulseTimestampMs = if (classification.didFireGun) nowMs else 0L,
            frameTimestampMs = nowMs,
            inferenceTimeMs = inferenceMs,
            delegateName = activeDelegateName,
        )
        onTrackingFrame(frame, classification.didFireGun)
    }

    fun close() {
        isClosing.set(true)
        isInitialized.set(false)
        runCatching { handLandmarker?.close() }
        handLandmarker = null
        classifier.reset()
    }
}
