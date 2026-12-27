package com.example.ui.components

import android.util.Log
import android.view.Surface
import android.view.ViewGroup
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.model.HandGesture
import com.example.model.HandTrackingFrame
import com.example.ui.theme.AcidEmerald
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberMagenta
import com.example.ui.theme.GlassObsidian
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WhiteHot
import java.util.concurrent.Executors

private val HAND_CONNECTIONS = arrayOf(
    0 to 1, 1 to 2, 2 to 3, 3 to 4,
    0 to 5, 5 to 6, 6 to 7, 7 to 8,
    5 to 9, 9 to 10, 10 to 11, 11 to 12,
    9 to 13, 13 to 14, 14 to 15, 15 to 16,
    13 to 17, 17 to 18, 18 to 19, 19 to 20,
    0 to 17,
)

/**
 * Reusable live CameraX preview + glowing neon MediaPipe 21-point hand skeleton overlay.
 * Scales seamlessly from compact PiP in Solo Mode to hero tracking deck in TV Cast Mode.
 */
@Composable
fun CameraTrackingDeck(
    trackingFrame: HandTrackingFrame,
    useFrontCamera: Boolean,
    isExpanded: Boolean,
    showExpandToggle: Boolean,
    onFlipCamera: () -> Unit,
    onToggleExpand: () -> Unit,
    onAnalyzeFrame: (ImageProxy) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val localView = LocalView.current
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            contentDescription = context.getString(R.string.cd_camera_preview)
        }
    }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose { analysisExecutor.shutdown() }
    }

    DisposableEffect(lifecycleOwner, useFrontCamera) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val listener = Runnable {
            runCatching {
                val cameraProvider = providerFuture.get()
                val rotation = localView.display?.rotation ?: Surface.ROTATION_0
                val preview = Preview.Builder()
                    .setTargetRotation(rotation)
                    .build()
                    .also { it.surfaceProvider = previewView.surfaceProvider }

                val analyzer = ImageAnalysis.Builder()
                    .setTargetRotation(rotation)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                    .build()
                    .also { analysis ->
                        analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                            onAnalyzeFrame(imageProxy)
                        }
                    }

                val selector = if (useFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }

                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, analyzer)
            }.onFailure { err ->
                Log.w("CameraTrackingDeck", "Camera bind failed: ${err.message}")
            }
        }
        providerFuture.addListener(listener, ContextCompat.getMainExecutor(context))

        onDispose {
            runCatching {
                if (providerFuture.isDone) {
                    providerFuture.get().unbindAll()
                }
            }
        }
    }

    val borderColor = when {
        trackingFrame.isGunAiming -> CyberMagenta
        trackingFrame.hands.isNotEmpty() -> CyberCyan
        else -> Color(0xFF263654)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(GlassObsidian)
            .border(1.5.dp, borderColor, RoundedCornerShape(16.dp)),
    ) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize(),
        )

        // Subtle dark cyber tint over camera feed for crisp neon skeleton readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x55030408)),
        )

        // 21-point MediaPipe Hand Skeleton & Finger-Gun Aim Overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            for (hand in trackingFrame.hands) {
                val pts = hand.landmarks
                if (pts.size < 21) continue
                val lineColor = if (hand.gesture == HandGesture.FINGER_GUN) CyberMagenta else CyberCyan

                // Glow bone connections
                for ((a, b) in HAND_CONNECTIONS) {
                    val start = Offset(pts[a].x * w, pts[a].y * h)
                    val end = Offset(pts[b].x * w, pts[b].y * h)
                    drawLine(
                        color = lineColor.copy(alpha = 0.42f),
                        start = start,
                        end = end,
                        strokeWidth = 7f,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = lineColor,
                        start = start,
                        end = end,
                        strokeWidth = 2.6f,
                        cap = StrokeCap.Round,
                    )
                }

                // Joint nodes
                for (i in pts.indices) {
                    val center = Offset(pts[i].x * w, pts[i].y * h)
                    val isTip = i == 4 || i == 8 || i == 12 || i == 16 || i == 20
                    drawCircle(
                        color = if (isTip) WhiteHot else lineColor,
                        radius = if (isTip) 6f else 3.8f,
                        center = center,
                    )
                }

                // Finger-gun laser aim preview inside camera view
                if (hand.gesture == HandGesture.FINGER_GUN) {
                    val tip = Offset(pts[8].x * w, pts[8].y * h)
                    val aim = Offset(hand.aimX * w, hand.aimY * h)
                    drawLine(
                        color = CyberMagenta,
                        start = tip,
                        end = aim,
                        strokeWidth = 3f,
                        cap = StrokeCap.Round,
                    )
                    drawCircle(
                        color = CyberMagenta,
                        radius = 12f,
                        center = aim,
                        style = Stroke(width = 2.2f),
                    )
                }
            }
        }

        // Top overlay status dot + inference readout
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .background(Color(0xAA030408), RoundedCornerShape(8.dp))
                    .padding(horizontal = 7.dp, vertical = 3.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                trackingFrame.isGunAiming -> CyberMagenta
                                trackingFrame.hands.isNotEmpty() -> AcidEmerald
                                else -> WarningAmber
                            }
                        ),
                )
                Text(
                    text = if (trackingFrame.hands.isNotEmpty()) trackingFrame.primaryGesture.label else "SCAN",
                    style = MaterialTheme.typography.labelSmall,
                    color = WhiteHot,
                    maxLines = 1,
                )
            }
        }

        // Bottom control row: Flip Camera + Expand/Collapse PiP
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(2.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onFlipCamera,
                modifier = Modifier.testTag("flip_camera_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Cameraswitch,
                    contentDescription = stringResource(R.string.cd_flip_camera),
                    tint = WhiteHot,
                    modifier = Modifier.size(19.dp),
                )
            }
            if (showExpandToggle) {
                IconButton(
                    onClick = onToggleExpand,
                    modifier = Modifier.testTag("expand_pip_button"),
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Rounded.CloseFullscreen else Icons.Rounded.OpenInFull,
                        contentDescription = stringResource(R.string.action_track_hands),
                        tint = CyberCyan,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/**
 * Headless CameraX ImageAnalysis pipeline for full-screen Solo Phone Mode.
 * Runs live MediaPipe 21-point hand tracking with zero preview window covering the 1,000-blade arena.
 */
@Composable
fun HeadlessCameraTracker(
    useFrontCamera: Boolean,
    onAnalyzeFrame: (ImageProxy) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val localView = LocalView.current
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose { analysisExecutor.shutdown() }
    }

    DisposableEffect(lifecycleOwner, useFrontCamera) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val listener = Runnable {
            runCatching {
                val cameraProvider = providerFuture.get()
                val rotation = localView.display?.rotation ?: Surface.ROTATION_0
                val analyzer = ImageAnalysis.Builder()
                    .setTargetRotation(rotation)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                    .build()
                    .also { analysis ->
                        analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                            onAnalyzeFrame(imageProxy)
                        }
                    }

                val selector = if (useFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }

                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(lifecycleOwner, selector, analyzer)
            }.onFailure { err ->
                Log.w("HeadlessCameraTracker", "Headless camera bind failed: ${err.message}")
            }
        }
        providerFuture.addListener(listener, ContextCompat.getMainExecutor(context))

        onDispose {
            runCatching {
                if (providerFuture.isDone) {
                    providerFuture.get().unbindAll()
                }
            }
        }
    }
}

