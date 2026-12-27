package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurCircular
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cyclone
import androidx.compose.material.icons.rounded.DoubleArrow
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BladeFormation
import com.example.model.BladePalette
import com.example.model.CastDisplayState
import com.example.model.HandGesture
import com.example.model.SimulationSettings
import com.example.ui.theme.AcidEmerald
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberMagenta
import com.example.ui.theme.GlassObsidian
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.GlassSurfaceHigh
import com.example.ui.theme.HairlineSlate
import com.example.ui.theme.PlasmaViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WhiteHot

fun formationIcon(formation: BladeFormation): ImageVector = when (formation) {
    BladeFormation.HALO -> Icons.Rounded.AutoAwesome
    BladeFormation.SHIELD_DOME -> Icons.Rounded.Shield
    BladeFormation.VORTEX -> Icons.Rounded.Cyclone
    BladeFormation.SPEAR_VOLLEY -> Icons.Rounded.DoubleArrow
    BladeFormation.RAZOR_WALL -> Icons.Rounded.Waves
    BladeFormation.SPHERE -> Icons.Rounded.BlurCircular
    BladeFormation.COLOSSAL_SWORD -> Icons.Rounded.Bolt
}

@Composable
fun CyberTopBar(
    bladeCount: Int,
    fps: Int,
    showTelemetry: Boolean,
    isCameraEnabled: Boolean,
    isCameraPreviewVisible: Boolean,
    isTvConnected: Boolean,
    onToggleCamera: () -> Unit,
    onToggleCameraPreview: (() -> Unit)?,
    onOpenCast: () -> Unit,
    onOpenGestures: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Brand & live telemetry badge
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "KILOBLADE",
                style = MaterialTheme.typography.headlineSmall,
                color = CyberCyan,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (showTelemetry) {
                Text(
                    text = "$bladeCount BLADES  //  $fps FPS",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                )
            }
        }

        // Action icons row (every interactive element >= 48.dp touch target)
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Camera tracking pill
            Surface(
                onClick = onToggleCamera,
                shape = RoundedCornerShape(24.dp),
                color = if (isCameraEnabled) CyberCyan.copy(alpha = 0.22f) else GlassObsidian,
                border = BorderStroke(1.dp, if (isCameraEnabled) CyberCyan else HairlineSlate),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("toggle_camera_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = if (isCameraEnabled) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                        contentDescription = stringResource(R.string.cd_toggle_camera),
                        tint = if (isCameraEnabled) CyberCyan else TextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = if (isCameraEnabled) "CAM" else "TRACK",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isCameraEnabled) WhiteHot else TextSecondary,
                    )
                }
            }

            // Quick peek camera preview toggle when hand tracking is running in Solo Mode
            if (isCameraEnabled && onToggleCameraPreview != null) {
                IconButton(
                    onClick = onToggleCameraPreview,
                    modifier = Modifier.testTag("toggle_solo_preview_button"),
                ) {
                    Icon(
                        imageVector = if (isCameraPreviewVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = stringResource(R.string.cd_toggle_camera_preview),
                        tint = if (isCameraPreviewVisible) CyberCyan else TextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            IconButton(
                onClick = onOpenCast,
                modifier = Modifier.testTag("cast_tv_button"),
            ) {
                Icon(
                    imageVector = if (isTvConnected) Icons.Rounded.CastConnected else Icons.Rounded.Cast,
                    contentDescription = stringResource(R.string.cd_cast_tv),
                    tint = if (isTvConnected) AcidEmerald else TextPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }

            IconButton(
                onClick = onOpenGestures,
                modifier = Modifier.testTag("gestures_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                    contentDescription = stringResource(R.string.cd_gestures_button),
                    tint = TextPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("settings_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = stringResource(R.string.cd_settings_button),
                    tint = TextPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
fun FormationSelectorRow(
    activeFormation: BladeFormation,
    isGunLocked: Boolean,
    attacksEnabled: Boolean,
    onSelectFormation: (BladeFormation) -> Unit,
    onToggleGunLock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Finger-Gun Free Flow Swarm toggle chip
        item(key = "gun_lock") {
            val bg by animateColorAsState(
                if (isGunLocked) CyberMagenta.copy(alpha = 0.28f) else GlassObsidian,
                label = "gun_bg",
            )
            val border = if (isGunLocked) CyberMagenta else HairlineSlate
            Surface(
                onClick = onToggleGunLock,
                shape = RoundedCornerShape(12.dp),
                color = bg,
                border = BorderStroke(1.2.dp, border),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("gun_lock_chip"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GpsFixed,
                        contentDescription = stringResource(R.string.status_gun_lock),
                        tint = if (isGunLocked) CyberMagenta else TextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = when {
                            isGunLocked && attacksEnabled -> "AIM LOCK"
                            isGunLocked -> "FLOW ON"
                            attacksEnabled -> "GUN AIM"
                            else -> "FREE FLOW"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isGunLocked) WhiteHot else TextSecondary,
                    )
                }
            }
        }

        items(BladeFormation.entries, key = { it.name }) { formation ->
            val selected = activeFormation == formation
            val bg by animateColorAsState(
                if (selected) CyberCyan.copy(alpha = 0.22f) else GlassObsidian,
                label = "form_bg_${formation.name}",
            )
            val border = if (selected) CyberCyan else HairlineSlate
            Surface(
                onClick = { onSelectFormation(formation) },
                shape = RoundedCornerShape(12.dp),
                color = bg,
                border = BorderStroke(if (selected) 1.4.dp else 1.dp, border),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("formation_chip_${formation.name.lowercase()}"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = formationIcon(formation),
                        contentDescription = formation.displayName,
                        tint = if (selected) CyberCyan else TextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = formation.shortName.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) WhiteHot else TextSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun AttackReactorButton(
    label: String,
    isGunLocked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val startCol = if (isGunLocked) CyberMagenta else CyberCyan
    val endCol = if (isGunLocked) Color(0xFFFF6B00) else PlasmaViolet
    Box(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.horizontalGradient(listOf(startCol.copy(alpha = 0.9f), endCol.copy(alpha = 0.9f)))
            )
            .border(1.dp, WhiteHot.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 12.dp)
            .testTag("unleash_attack_button"),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = if (isGunLocked) Icons.Rounded.GpsFixed else Icons.Rounded.FlashOn,
                contentDescription = stringResource(R.string.cd_fire_attack),
                tint = VoidBlack,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = VoidBlack,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    isLocked: Boolean,
    isGunLocked: Boolean,
    modifier: Modifier = Modifier,
) {
    val dotColor = when {
        isGunLocked -> CyberMagenta
        isLocked -> AcidEmerald
        else -> WarningAmber
    }
    Row(
        modifier = modifier
            .background(GlassObsidian, RoundedCornerShape(20.dp))
            .border(1.dp, dotColor.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GestureGuideSheet(
    onSelectFormation: (BladeFormation) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = GlassSurface,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "GESTURE ARSENAL",
                    style = MaterialTheme.typography.headlineSmall,
                    color = CyberCyan,
                )
                Text(
                    text = "OFFLINE",
                    style = MaterialTheme.typography.labelSmall,
                    color = AcidEmerald,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Hold each pose briefly in front of your camera to morph all 1,000 blades, or tap any row to test instantly.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
            Spacer(modifier = Modifier.height(14.dp))

            val entries = HandGesture.entries.filter { it != HandGesture.NONE }
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.heightIn(max = 420.dp),
            ) {
                items(entries, key = { it.name }) { gesture ->
                    val isGun = gesture == HandGesture.FINGER_GUN
                    Surface(
                        onClick = {
                            gesture.mappedFormation?.let(onSelectFormation)
                            onDismiss()
                        },
                        color = GlassSurfaceHigh,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isGun) CyberMagenta.copy(alpha = 0.6f) else HairlineSlate,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isGun) CyberMagenta.copy(alpha = 0.18f)
                                        else CyberCyan.copy(alpha = 0.14f)
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = when (gesture) {
                                        HandGesture.FINGER_GUN -> Icons.Rounded.GpsFixed
                                        HandGesture.DUAL_HAND_FUSE -> Icons.Rounded.Bolt
                                        else -> gesture.mappedFormation?.let(::formationIcon)
                                            ?: Icons.Rounded.PanTool
                                    },
                                    contentDescription = gesture.label,
                                    tint = if (isGun) CyberMagenta else CyberCyan,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = gesture.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = WhiteHot,
                                )
                                Text(
                                    text = if (isGun) "Breaks out of shapes so all swords flow smoothly where you point"
                                    else gesture.actionSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                            if (gesture.mappedFormation != null) {
                                Text(
                                    text = "TRY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyberCyan,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: SimulationSettings,
    onUpdateSettings: (SimulationSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = GlassSurface,
        contentColor = TextPrimary,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text(
                    text = "BLADE ENGINE",
                    style = MaterialTheme.typography.headlineSmall,
                    color = CyberCyan,
                )
            }

            // Neon color theme selector
            item {
                Text(
                    text = "NEON PALETTE",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BladePalette.entries.forEach { pal ->
                        val selected = settings.palette == pal
                        Surface(
                            onClick = { onUpdateSettings(settings.copy(palette = pal)) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) GlassSurfaceHigh else VoidBlack,
                            border = BorderStroke(
                                if (selected) 1.5.dp else 1.dp,
                                if (selected) Color(pal.primaryHex) else HairlineSlate,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(Color(pal.primaryHex)),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(Color(pal.secondaryHex)),
                                    )
                                }
                                Text(
                                    text = pal.label.substringBefore(" "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WhiteHot,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // Blade Count slider
            item {
                SettingSliderRow(
                    label = "BLADE COUNT",
                    valueText = "${settings.bladeCount}",
                    value = settings.bladeCount.toFloat(),
                    range = 400f..1200f,
                    onValueChange = { onUpdateSettings(settings.copy(bladeCount = (it / 50f).toInt() * 50)) },
                )
            }

            item {
                SettingSliderRow(
                    label = "TRAIL LENGTH",
                    valueText = "${(settings.trailIntensity * 100).toInt()}%",
                    value = settings.trailIntensity,
                    range = 0f..1f,
                    onValueChange = { onUpdateSettings(settings.copy(trailIntensity = it)) },
                )
            }

            item {
                SettingSliderRow(
                    label = "NEON GLOW",
                    valueText = "${(settings.glowIntensity * 100).toInt()}%",
                    value = settings.glowIntensity,
                    range = 0.25f..1f,
                    onValueChange = { onUpdateSettings(settings.copy(glowIntensity = it)) },
                )
            }

            item {
                SettingSliderRow(
                    label = "MOTION SNAPPINESS",
                    valueText = "${(settings.responsiveness * 100).toInt()}%",
                    value = settings.responsiveness,
                    range = 0.25f..1f,
                    onValueChange = { onUpdateSettings(settings.copy(responsiveness = it)) },
                )
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "SOLO FULL-SCREEN DISPLAY",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyberCyan,
                )
            }
            item {
                SettingToggleRow(
                    label = "Show Camera Preview (Solo)",
                    subtitle = "Off by default for pure full-screen blades with background hand tracking",
                    checked = settings.showSoloCameraPreview,
                    onCheckedChange = { onUpdateSettings(settings.copy(showSoloCameraPreview = it)) },
                )
            }
            item {
                SettingToggleRow(
                    label = "Show Bottom Control Bar",
                    subtitle = "Hide formation buttons for unobstructed full-screen control",
                    checked = settings.showSoloControlsHud,
                    onCheckedChange = { onUpdateSettings(settings.copy(showSoloControlsHud = it)) },
                )
            }
            item {
                SettingToggleRow(
                    label = "Hand Energy Nodes",
                    subtitle = "Show subtle glowing rings where your hands are tracked",
                    checked = settings.showHandAnchorsOnArena,
                    onCheckedChange = { onUpdateSettings(settings.copy(showHandAnchorsOnArena = it)) },
                )
            }
            item {
                SettingToggleRow(
                    label = "Show HUD Telemetry",
                    subtitle = "Display live blade count and FPS in top bar",
                    checked = settings.showFpsCounter,
                    onCheckedChange = { onUpdateSettings(settings.copy(showFpsCounter = it)) },
                )
            }
            item {
                SettingToggleRow(
                    label = "Enable Attack Features",
                    subtitle = "Optional bursts, attack button, double-tap strikes & gun thumb-flick fire",
                    checked = settings.attacksEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(attacksEnabled = it)) },
                )
            }
            item {
                SettingToggleRow(
                    label = "Mirror Front Camera",
                    subtitle = "Natural left/right feel when aiming",
                    checked = settings.mirrorCamera,
                    onCheckedChange = { onUpdateSettings(settings.copy(mirrorCamera = it)) },
                )
            }
            item {
                SettingToggleRow(
                    label = "Pure TV Mode",
                    subtitle = "Hide formation watermark on TV screen",
                    checked = settings.cleanTvMode,
                    onCheckedChange = { onUpdateSettings(settings.copy(cleanTvMode = it)) },
                )
            }
            item {
                SettingToggleRow(
                    label = "Cyber Synth SFX",
                    subtitle = "Offline procedural morph & strike audio",
                    checked = settings.audioEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(audioEnabled = it)) },
                )
            }
            item {
                SettingToggleRow(
                    label = "Haptic Strike Pulses",
                    subtitle = "Tactile feedback on bursts & morph locks",
                    checked = settings.hapticsEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(hapticsEnabled = it)) },
                )
            }
        }
    }
}

@Composable
private fun SettingSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(text = valueText, style = MaterialTheme.typography.labelSmall, color = CyberCyan)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = CyberCyan,
                activeTrackColor = CyberCyan,
                inactiveTrackColor = HairlineSlate,
            ),
        )
    }
}

@Composable
private fun SettingToggleRow(
    label: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.titleSmall, color = WhiteHot)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = VoidBlack,
                checkedTrackColor = CyberCyan,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = GlassSurfaceHigh,
            ),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TvCastSheet(
    castState: CastDisplayState,
    onOpenCastSettings: () -> Unit,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = GlassSurface,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tv,
                    contentDescription = null,
                    tint = if (castState.isConnected) AcidEmerald else CyberCyan,
                    modifier = Modifier.size(26.dp),
                )
                Text(
                    text = stringResource(R.string.tv_cast_sheet_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = WhiteHot,
                )
            }

            if (castState.isConnected) {
                Surface(
                    color = AcidEmerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AcidEmerald),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = AcidEmerald,
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.tv_cast_connected_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = AcidEmerald,
                            )
                            Text(
                                text = "${castState.displayName} (${castState.widthPx}×${castState.heightPx})",
                                style = MaterialTheme.typography.titleSmall,
                                color = WhiteHot,
                            )
                        }
                    }
                }
                Text(
                    text = "Pure blade visuals are projecting directly to your TV with zero UI clutter. Your phone is now locked as your Camera Tracking Deck.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            } else {
                Text(
                    text = stringResource(R.string.tv_cast_disconnected_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Button(
                    onClick = onOpenCastSettings,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberCyan,
                        contentColor = VoidBlack,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("open_cast_settings_button"),
                ) {
                    Icon(imageVector = Icons.Rounded.Cast, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.tv_cast_open_settings),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                OutlinedButton(
                    onClick = onRefresh,
                    border = BorderStroke(1.dp, HairlineSlate),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    Text(text = "RESCAN DISPLAYS", color = TextPrimary, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraRationaleSheet(
    onEnable: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = GlassSurface,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = AcidEmerald,
                    modifier = Modifier.size(26.dp),
                )
                Text(
                    text = stringResource(R.string.camera_rationale_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = WhiteHot,
                )
            }
            Text(
                text = stringResource(R.string.camera_rationale_body),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
            Button(
                onClick = onEnable,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyberCyan,
                    contentColor = VoidBlack,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("grant_camera_button"),
            ) {
                Icon(imageVector = Icons.Rounded.Videocam, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_grant_camera),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, HairlineSlate),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Text(
                    text = stringResource(R.string.action_dismiss),
                    color = TextSecondary,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}
