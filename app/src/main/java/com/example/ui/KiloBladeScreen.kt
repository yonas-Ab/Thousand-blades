package com.example.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageProxy
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.ArenaUiState
import com.example.model.BladeFormation
import com.example.simulation.BladeArenaView
import com.example.simulation.BladeSimulationEngine
import com.example.ui.components.AttackReactorButton
import com.example.ui.components.CameraRationaleSheet
import com.example.ui.components.CameraTrackingDeck
import com.example.ui.components.CyberTopBar
import com.example.ui.components.FormationSelectorRow
import com.example.ui.components.GestureGuideSheet
import com.example.ui.components.HeadlessCameraTracker
import com.example.ui.components.SettingsSheet
import com.example.ui.components.StatusPill
import com.example.ui.components.TvCastSheet
import com.example.ui.theme.AcidEmerald
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberMagenta
import com.example.ui.theme.GlassObsidian
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.HairlineSlate
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.WhiteHot

@Composable
fun KiloBladeScreen(
    viewModel: ArenaViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onCameraPermissionResult(granted)
    }

    // Keep the physics simulation stepping reliably via one hidden or active ArenaView
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(VoidBlack),
    ) {
        if (state.castState.isConnected) {
            // Dual-Screen TV Cast Mode: TV renders the pure 1,000-blade arena;
            // Phone transforms into the dedicated Camera Tracking Deck + Touch Aim Pad!
            TvControllerDeckLayout(
                state = state,
                engine = viewModel.engine,
                onToggleCamera = viewModel::toggleCameraRequested,
                onOpenCast = { viewModel.setCastSheetVisible(true) },
                onOpenGestures = { viewModel.setGestureSheetVisible(true) },
                onOpenSettings = { viewModel.setSettingsSheetVisible(true) },
                onFlipCamera = viewModel::flipCamera,
                onAnalyzeFrame = viewModel::analyzeCameraFrame,
                onTouchAim = { x, y -> viewModel.onTouchAim(x, y, isGunDrag = state.isGunLocked) },
                onTouchRelease = viewModel::onTouchRelease,
                onSelectFormation = viewModel::selectFormation,
                onToggleGunLock = viewModel::toggleGunLockManual,
                onUnleash = viewModel::unleashAttack,
            )
        } else {
            // Solo Phone Mode: Full-bleed void-black 1,000-blade arena with optional PiP camera feed
            SoloPhoneArenaLayout(
                state = state,
                engine = viewModel.engine,
                onToggleCamera = viewModel::toggleCameraRequested,
                onToggleCameraPreview = viewModel::toggleSoloCameraPreview,
                onToggleControlsHud = viewModel::toggleSoloControlsHud,
                onOpenCast = { viewModel.setCastSheetVisible(true) },
                onOpenGestures = { viewModel.setGestureSheetVisible(true) },
                onOpenSettings = { viewModel.setSettingsSheetVisible(true) },
                onFlipCamera = viewModel::flipCamera,
                onTogglePipExpand = viewModel::togglePipExpanded,
                onAnalyzeFrame = viewModel::analyzeCameraFrame,
                onTouchAim = { x, y -> viewModel.onTouchAim(x, y, isGunDrag = state.isGunLocked) },
                onTouchRelease = viewModel::onTouchRelease,
                onSelectFormation = viewModel::selectFormation,
                onToggleGunLock = viewModel::toggleGunLockManual,
                onUnleash = viewModel::unleashAttack,
            )
        }

        // Modal Bottom Sheets
        if (state.showGestureSheet) {
            GestureGuideSheet(
                onSelectFormation = viewModel::selectFormation,
                onDismiss = { viewModel.setGestureSheetVisible(false) },
            )
        }
        if (state.showSettingsSheet) {
            SettingsSheet(
                settings = state.settings,
                onUpdateSettings = viewModel::updateSettings,
                onDismiss = { viewModel.setSettingsSheetVisible(false) },
            )
        }
        if (state.showCastSheet) {
            TvCastSheet(
                castState = state.castState,
                onOpenCastSettings = { viewModel.openSystemCastSettings(context) },
                onRefresh = { viewModel.tvDisplayManager.refreshDisplays() },
                onDismiss = { viewModel.setCastSheetVisible(false) },
            )
        }
        if (state.showCameraRationale) {
            CameraRationaleSheet(
                onEnable = {
                    viewModel.dismissCameraRationale()
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                },
                onDismiss = viewModel::dismissCameraRationale,
            )
        }
    }
}

@Composable
private fun SoloPhoneArenaLayout(
    state: ArenaUiState,
    engine: BladeSimulationEngine,
    onToggleCamera: () -> Unit,
    onToggleCameraPreview: () -> Unit,
    onToggleControlsHud: () -> Unit,
    onOpenCast: () -> Unit,
    onOpenGestures: () -> Unit,
    onOpenSettings: () -> Unit,
    onFlipCamera: () -> Unit,
    onTogglePipExpand: () -> Unit,
    onAnalyzeFrame: (ImageProxy) -> Unit,
    onTouchAim: (Float, Float) -> Unit,
    onTouchRelease: () -> Unit,
    onSelectFormation: (BladeFormation) -> Unit,
    onToggleGunLock: () -> Unit,
    onUnleash: () -> Unit,
) {
    val arenaView = remember { mutableListOf<BladeArenaView>() }
    val showPreview = state.isCameraEnabled && state.settings.showSoloCameraPreview
    val showControls = state.settings.showSoloControlsHud

    // Run invisible headless MediaPipe hand tracking when camera is active & preview is hidden!
    if (state.isCameraEnabled && !state.settings.showSoloCameraPreview) {
        HeadlessCameraTracker(
            useFrontCamera = state.settings.useFrontCamera,
            onAnalyzeFrame = onAnalyzeFrame,
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Full-bleed hardware-accelerated 1,000-blade physics canvas with multi-touch aiming & double-tap strike
        AndroidView(
            factory = { ctx ->
                BladeArenaView(ctx).apply {
                    this.engine = engine
                    this.stepPhysics = true
                    this.showTvWatermark = false
                    arenaView.add(this)
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(state.isGunLocked, state.settings.attacksEnabled) {
                    detectTapGestures(
                        onTap = { offset ->
                            if (size.width > 0 && size.height > 0) {
                                onTouchAim(offset.x / size.width, offset.y / size.height)
                            }
                        },
                        onDoubleTap = { offset ->
                            if (size.width > 0 && size.height > 0) {
                                onTouchAim(offset.x / size.width, offset.y / size.height)
                            }
                            if (state.settings.attacksEnabled) {
                                onUnleash()
                            }
                        },
                    )
                }
                .pointerInput(state.isGunLocked) {
                    detectDragGestures(
                        onDragEnd = onTouchRelease,
                        onDragCancel = onTouchRelease,
                        onDrag = { change, _ ->
                            change.consume()
                            if (size.width > 0 && size.height > 0) {
                                onTouchAim(
                                    change.position.x / size.width,
                                    change.position.y / size.height,
                                )
                            }
                        },
                    )
                },
        )

        // Subtle top and bottom scrims so glass HUD text always stays crisp over glowing blades
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .background(
                    Brush.verticalGradient(listOf(VoidBlack.copy(alpha = 0.78f), Color.Transparent))
                ),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(190.dp)
                .background(
                    Brush.verticalGradient(listOf(Color.Transparent, VoidBlack.copy(alpha = 0.88f)))
                ),
        )

        // 2. Top Safe-Area HUD
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            CyberTopBar(
                bladeCount = state.settings.bladeCount,
                fps = state.fps,
                showTelemetry = state.settings.showFpsCounter,
                isCameraEnabled = state.isCameraEnabled,
                isCameraPreviewVisible = showPreview,
                isTvConnected = false,
                onToggleCamera = onToggleCamera,
                onToggleCameraPreview = onToggleCameraPreview,
                onOpenCast = onOpenCast,
                onOpenGestures = onOpenGestures,
                onOpenSettings = onOpenSettings,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(
                        text = if (state.isCameraEnabled && !showPreview && state.handCount == 0) {
                            "CAM HIDDEN // ${state.statusText}"
                        } else {
                            state.statusText
                        },
                        isLocked = state.handCount > 0,
                        isGunLocked = state.isGunLocked,
                    )
                    if (showControls) {
                        Text(
                            text = "${state.activeFormation.displayName}  •  ${state.activeFormation.gestureHint.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberCyan.copy(alpha = 0.85f),
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                }

                // Floating PiP Camera Tracking Feed ONLY when user explicitly enables preview in Solo mode
                if (showPreview) {
                    CameraTrackingDeck(
                        trackingFrame = state.trackingFrame,
                        useFrontCamera = state.settings.useFrontCamera,
                        isExpanded = state.isPipExpanded,
                        showExpandToggle = true,
                        onFlipCamera = onFlipCamera,
                        onToggleExpand = onTogglePipExpand,
                        onAnalyzeFrame = onAnalyzeFrame,
                        modifier = Modifier
                            .width(if (state.isPipExpanded) 196.dp else 116.dp)
                            .height(if (state.isPipExpanded) 256.dp else 152.dp),
                    )
                } else {
                    // Compact quick toggle to collapse/expand bottom formation controls for pure full-screen swords
                    IconButton(
                        onClick = onToggleControlsHud,
                        modifier = Modifier
                            .background(GlassObsidian, RoundedCornerShape(12.dp))
                            .border(1.dp, HairlineSlate, RoundedCornerShape(12.dp))
                            .testTag("toggle_controls_hud_button"),
                    ) {
                        Icon(
                            imageVector = if (showControls) Icons.Rounded.Fullscreen else Icons.Rounded.FullscreenExit,
                            contentDescription = stringResource(R.string.cd_toggle_controls_hud),
                            tint = CyberCyan,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        // 3. Dramatic Attack Banner Flash
        AnimatedVisibility(
            visible = state.lastAttackBanner != null,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 1.08f),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Text(
                text = state.lastAttackBanner ?: "",
                style = MaterialTheme.typography.displaySmall,
                color = WhiteHot,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .background(CyberMagenta.copy(alpha = 0.24f), RoundedCornerShape(10.dp))
                    .border(1.5.dp, CyberMagenta, RoundedCornerShape(10.dp))
                    .padding(horizontal = 20.dp, vertical = 10.dp),
            )
        }

        // 4. Bottom Formation Selector Carousel + Attack Reactor Button (collapsible for full-screen swords!)
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                FormationSelectorRow(
                    activeFormation = state.activeFormation,
                    isGunLocked = state.isGunLocked,
                    attacksEnabled = state.settings.attacksEnabled,
                    onSelectFormation = onSelectFormation,
                    onToggleGunLock = onToggleGunLock,
                )

                if (state.settings.attacksEnabled) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AttackReactorButton(
                            label = if (state.isGunLocked) stringResource(R.string.action_fire)
                            else stringResource(R.string.action_unleash),
                            isGunLocked = state.isGunLocked,
                            onClick = onUnleash,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dual-Screen TV Cast Controller Deck displayed on the phone whenever an external TV is attached.
 * The TV plays the pure void-black 1,000-blade arena with zero phone UI clutter.
 */
@Composable
private fun TvControllerDeckLayout(
    state: ArenaUiState,
    engine: BladeSimulationEngine,
    onToggleCamera: () -> Unit,
    onOpenCast: () -> Unit,
    onOpenGestures: () -> Unit,
    onOpenSettings: () -> Unit,
    onFlipCamera: () -> Unit,
    onAnalyzeFrame: (ImageProxy) -> Unit,
    onTouchAim: (Float, Float) -> Unit,
    onTouchRelease: () -> Unit,
    onSelectFormation: (BladeFormation) -> Unit,
    onToggleGunLock: () -> Unit,
    onUnleash: () -> Unit,
) {
    // Invisible 1x1 physics ticker on phone drives the shared engine cleanly for the TV Presentation
    AndroidView(
        factory = { ctx ->
            BladeArenaView(ctx).apply {
                this.engine = engine
                this.stepPhysics = true
                this.showTvWatermark = false
            }
        },
        modifier = Modifier.size(1.dp),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .navigationBarsPadding(),
    ) {
        CyberTopBar(
            bladeCount = state.settings.bladeCount,
            fps = state.fps,
            showTelemetry = state.settings.showFpsCounter,
            isCameraEnabled = state.isCameraEnabled,
            isCameraPreviewVisible = true,
            isTvConnected = true,
            onToggleCamera = onToggleCamera,
            onToggleCameraPreview = null,
            onOpenCast = onOpenCast,
            onOpenGestures = onOpenGestures,
            onOpenSettings = onOpenSettings,
        )

        // Connected TV Live Banner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(AcidEmerald.copy(alpha = 0.14f))
                .border(1.dp, AcidEmerald.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.CastConnected,
                contentDescription = null,
                tint = AcidEmerald,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = "TV LIVE: ${state.castState.displayName} (${state.castState.widthPx}×${state.castState.heightPx})",
                style = MaterialTheme.typography.labelSmall,
                color = WhiteHot,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${state.delegateName} ${state.inferenceMs}ms",
                style = MaterialTheme.typography.labelSmall,
                color = CyberCyan,
            )
        }

        // Main Hero Camera Hand Tracking Deck OR Touch Aim Pad fallback
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            if (state.isCameraEnabled) {
                CameraTrackingDeck(
                    trackingFrame = state.trackingFrame,
                    useFrontCamera = state.settings.useFrontCamera,
                    isExpanded = true,
                    showExpandToggle = false,
                    onFlipCamera = onFlipCamera,
                    onToggleExpand = {},
                    onAnalyzeFrame = onAnalyzeFrame,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                // Interactive Touch Aim Pad for blind TV control when camera is off
                TouchAimPad(
                    aimX = state.aimNormX,
                    aimY = state.aimNormY,
                    isGunLocked = state.isGunLocked,
                    onTouchAim = onTouchAim,
                    onTouchRelease = onTouchRelease,
                    onDoubleTapAttack = onUnleash,
                    onEnableCamera = onToggleCamera,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // Compact Touch Aim Strip beneath camera when camera is live (backup control!)
        if (state.isCameraEnabled) {
            TouchAimPad(
                aimX = state.aimNormX,
                aimY = state.aimNormY,
                isGunLocked = state.isGunLocked,
                onTouchAim = onTouchAim,
                onTouchRelease = onTouchRelease,
                onDoubleTapAttack = onUnleash,
                onEnableCamera = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .padding(horizontal = 14.dp, vertical = 4.dp),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusPill(
                text = state.statusText,
                isLocked = state.handCount > 0,
                isGunLocked = state.isGunLocked,
            )
            Text(
                text = state.activeFormation.displayName,
                style = MaterialTheme.typography.labelSmall,
                color = CyberCyan,
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        FormationSelectorRow(
            activeFormation = state.activeFormation,
            isGunLocked = state.isGunLocked,
            attacksEnabled = state.settings.attacksEnabled,
            onSelectFormation = onSelectFormation,
            onToggleGunLock = onToggleGunLock,
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (state.settings.attacksEnabled) {
            AttackReactorButton(
                label = if (state.isGunLocked) "FIRE BARRAGE ON TV" else "UNLEASH ${state.activeFormation.attackName}",
                isGunLocked = state.isGunLocked,
                onClick = onUnleash,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 12.dp),
            )
        } else {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun TouchAimPad(
    aimX: Float,
    aimY: Float,
    isGunLocked: Boolean,
    onTouchAim: (Float, Float) -> Unit,
    onTouchRelease: () -> Unit,
    onDoubleTapAttack: () -> Unit,
    onEnableCamera: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val accent = if (isGunLocked) CyberMagenta else CyberCyan
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(GlassSurface)
            .border(1.2.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .pointerInput(isGunLocked, onDoubleTapAttack) {
                detectTapGestures(
                    onTap = { off ->
                        if (size.width > 0 && size.height > 0) {
                            onTouchAim(off.x / size.width, off.y / size.height)
                        }
                    },
                    onDoubleTap = { off ->
                        if (size.width > 0 && size.height > 0) {
                            onTouchAim(off.x / size.width, off.y / size.height)
                        }
                        onDoubleTapAttack()
                    },
                )
            }
            .pointerInput(isGunLocked) {
                detectDragGestures(
                    onDragEnd = onTouchRelease,
                    onDragCancel = onTouchRelease,
                    onDrag = { change, _ ->
                        change.consume()
                        if (size.width > 0 && size.height > 0) {
                            onTouchAim(
                                change.position.x / size.width,
                                change.position.y / size.height,
                            )
                        }
                    },
                )
            }
            .testTag("touch_aim_pad"),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Subtle crosshair grid
            for (i in 1..3) {
                drawLine(
                    color = HairlineSlate.copy(alpha = 0.5f),
                    start = Offset(w * i / 4f, 0f),
                    end = Offset(w * i / 4f, h),
                    strokeWidth = 1f,
                )
                drawLine(
                    color = HairlineSlate.copy(alpha = 0.5f),
                    start = Offset(0f, h * i / 4f),
                    end = Offset(w, h * i / 4f),
                    strokeWidth = 1f,
                )
            }
            val cx = aimX * w
            val cy = aimY * h
            drawCircle(
                color = accent,
                radius = 18f,
                center = Offset(cx, cy),
                style = Stroke(width = 2.4f),
            )
            drawCircle(
                color = WhiteHot,
                radius = 4f,
                center = Offset(cx, cy),
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            if (onEnableCamera != null) {
                Icon(
                    imageVector = Icons.Rounded.GpsFixed,
                    contentDescription = stringResource(R.string.cd_touch_aim_pad),
                    tint = accent.copy(alpha = 0.8f),
                    modifier = Modifier.size(32.dp),
                )
                Text(
                    text = "DRAG TO GUIDE BLADES ON TV",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
                Button(
                    onClick = onEnableCamera,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberCyan,
                        contentColor = VoidBlack,
                    ),
                    modifier = Modifier.testTag("deck_enable_camera_button"),
                ) {
                    Icon(imageVector = Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.action_track_hands), style = MaterialTheme.typography.labelLarge)
                }
            } else {
                Text(
                    text = "TOUCH GUIDE PAD",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary.copy(alpha = 0.72f),
                    modifier = Modifier
                        .background(GlassObsidian, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
    }
}
