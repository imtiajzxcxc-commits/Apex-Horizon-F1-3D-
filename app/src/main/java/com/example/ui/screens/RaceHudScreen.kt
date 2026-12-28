package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game3d.RaceInputState
import com.example.model.CameraMode
import com.example.model.ControlButtonConfig
import com.example.model.ControlButtonId
import com.example.model.GraphicsQuality
import com.example.model.RaceHudState
import com.example.model.formatRaceTime
import com.example.ui.theme.CarbonObsidian
import com.example.ui.theme.DrsCyan
import com.example.ui.theme.ErsGold
import com.example.ui.theme.HairlineSteel
import com.example.ui.theme.PaddockElevated
import com.example.ui.theme.PaddockSlate
import com.example.ui.theme.RacingScarlet
import com.example.ui.theme.SnowIceBlue
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrackGreen
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun RaceHudScreen(
    hud: RaceHudState,
    controlLayout: Map<ControlButtonId, ControlButtonConfig>,
    cameraMode: CameraMode,
    graphicsQuality: GraphicsQuality,
    soundEnabled: Boolean,
    isOnline: Boolean,
    isFullscreen: Boolean,
    inputState: RaceInputState,
    onToggleCamera: () -> Unit,
    onToggleGraphics: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onCustomizeControls: () -> Unit,
    onNextLevel: () -> Unit,
    onGarage: () -> Unit,
    onHome: () -> Unit
) {
    val pressedState = remember { mutableStateMapOf<ControlButtonId, Boolean>() }

    Box(modifier = Modifier.fillMaxSize()) {
        // Dynamic DRS / High-Speed edge lines
        if (hud.isDrsActive || hud.speedKmh > 250) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val lineColor = if (hud.isDrsActive) DrsCyan.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.14f)
                for (i in 0 until 18) {
                    val ang = (i * 20.0) * Math.PI / 180.0
                    val r0 = size.minDimension * 0.42f
                    val r1 = size.maxDimension * 0.65f
                    drawLine(
                        color = lineColor,
                        start = Offset(cx + (cos(ang) * r0).toFloat(), cy + (sin(ang) * r0).toFloat()),
                        end = Offset(cx + (cos(ang) * r1).toFloat(), cy + (sin(ang) * r1).toFloat()),
                        strokeWidth = if (hud.isDrsActive) 3.5f else 2f
                    )
                }
            }
        }

        // Safe-area HUD Chrome
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            val wPx = with(LocalDensity.current) { maxWidth.toPx() }
            val hPx = with(LocalDensity.current) { maxHeight.toPx() }

            // TOP TELEMETRY BAR
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Left: Position, Lap, Checkpoint, Timers
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = RacingScarlet,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, TextPrimary.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text("P${hud.position}", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                            Text("/${hud.totalRacers}", style = MaterialTheme.typography.labelSmall, color = TextPrimary.copy(alpha = 0.8f), modifier = Modifier.padding(bottom = 2.dp, start = 1.dp))
                        }
                    }

                    Surface(
                        color = CarbonObsidian.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, HairlineSteel)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
                            Text(
                                text = "LAP ${hud.lap}/${hud.totalLaps}  •  CP ${hud.checkpointIndex}/${hud.totalCheckpoints}",
                                style = MaterialTheme.typography.labelMedium,
                                color = DrsCyan
                            )
                            Text(
                                text = "${formatRaceTime(hud.raceTimeMs)}  •  BEST ${hud.bestLapMs?.let { formatRaceTime(it) } ?: "--:--.--"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                        }
                    }

                    if (!isOnline) {
                        Surface(
                            color = ErsGold.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, ErsGold)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Default.CloudOff, null, tint = ErsGold, modifier = Modifier.size(12.dp))
                                Text("OFFLINE", style = MaterialTheme.typography.labelSmall, color = ErsGold)
                            }
                        }
                    }
                }

                // Right: Mini-map + utility toggles + Pause
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                    // Mini-Map Radar
                    Surface(
                        color = CarbonObsidian.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, HairlineSteel),
                        modifier = Modifier.size(66.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(7.dp)) {
                            val pts = hud.miniMapTrack
                            if (pts.size >= 2) {
                                val path = Path()
                                pts.forEachIndexed { idx, (nx, ny) ->
                                    val px = nx * size.width
                                    val py = ny * size.height
                                    if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                                }
                                path.close()
                                drawPath(path, Color.White.copy(alpha = 0.55f), style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                            }
                            hud.miniMapDots.forEach { d ->
                                drawCircle(
                                    color = if (d.isPlayer) DrsCyan else Color(d.colorHex),
                                    radius = if (d.isPlayer) 5.5f else 3.8f,
                                    center = Offset(d.x * size.width, d.y * size.height)
                                )
                            }
                        }
                    }

                    // Compact quick toggles
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.End) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            QuickHudChip(Icons.Default.Videocam, cameraMode.label, onToggleCamera, "hud_camera_toggle")
                            QuickHudChip(Icons.Default.GraphicEq, graphicsQuality.label, onToggleGraphics, "hud_graphics_toggle")
                            IconButton(
                                onClick = onToggleSound,
                                modifier = Modifier
                                    .background(CarbonObsidian.copy(alpha = 0.78f), RoundedCornerShape(8.dp))
                                    .border(1.dp, HairlineSteel, RoundedCornerShape(8.dp))
                                    .testTag("hud_sound_toggle")
                            ) {
                                Icon(
                                    if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                    contentDescription = "Sound toggle",
                                    tint = if (soundEnabled) TrackGreen else TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = onToggleFullscreen,
                                modifier = Modifier
                                    .background(CarbonObsidian.copy(alpha = 0.78f), RoundedCornerShape(8.dp))
                                    .border(1.dp, HairlineSteel, RoundedCornerShape(8.dp))
                                    .testTag("hud_fullscreen_toggle")
                            ) {
                                Icon(
                                    if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                    contentDescription = "Fullscreen",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = onPause,
                                modifier = Modifier
                                    .background(RacingScarlet.copy(alpha = 0.88f), RoundedCornerShape(8.dp))
                                    .testTag("hud_pause_button")
                            ) {
                                Icon(Icons.Default.Pause, contentDescription = "Pause", tint = TextPrimary, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }

            // CENTER BANNERS: 5-Red Lights Out / GO! / Wrong Way / Ice Zone
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 62.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AnimatedVisibility(visible = hud.countdownActive && !hud.paused) {
                    Surface(
                        color = CarbonObsidian.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, HairlineSteel)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            for (i in 1..5) {
                                val lit = i <= hud.lightsOutStep
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .background(if (lit) RacingScarlet else PaddockElevated, CircleShape)
                                        .border(1.5.dp, if (lit) Color(0xFFFF8880) else HairlineSteel, CircleShape)
                                )
                            }
                        }
                    }
                }
                AnimatedVisibility(visible = hud.goBannerActive && !hud.paused) {
                    Surface(
                        color = TrackGreen,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "LIGHTS OUT — GO!",
                            style = MaterialTheme.typography.headlineMedium,
                            color = CarbonObsidian,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                        )
                    }
                }
                AnimatedVisibility(visible = hud.wrongWay && !hud.finished && !hud.paused) {
                    Surface(
                        color = RacingScarlet,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, TextPrimary)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Warning, null, tint = ErsGold, modifier = Modifier.size(18.dp))
                            Text("WRONG WAY", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                    }
                }
                AnimatedVisibility(visible = hud.onIceZone && !hud.finished && !hud.paused) {
                    Surface(
                        color = SnowIceBlue.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, SnowIceBlue)
                    ) {
                        Text(
                            text = "LOW GRIP • ICE ZONE",
                            style = MaterialTheme.typography.labelSmall,
                            color = SnowIceBlue,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // BOTTOM CENTER TELEMETRY: Speed, Gear, RPM Bar, ERS/DRS Bar
            Surface(
                color = CarbonObsidian.copy(alpha = 0.80f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, HairlineSteel),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
                    .width(248.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    // RPM shift LED dots
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        for (i in 0 until 12) {
                            val active = i < (hud.rpmFraction * 12).toInt()
                            val col = when {
                                !active -> PaddockElevated
                                i < 5 -> TrackGreen
                                i < 9 -> ErsGold
                                else -> RacingScarlet
                            }
                            Box(modifier = Modifier.weight(1f).height(4.dp).background(col, RoundedCornerShape(2.dp)))
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "%03d".format(hud.speedKmh),
                                style = MaterialTheme.typography.displayMedium,
                                color = if (hud.isDrsActive) DrsCyan else TextPrimary,
                                fontSize = 30.sp
                            )
                            Text("KM/H", style = MaterialTheme.typography.labelSmall, color = TextSecondary, modifier = Modifier.padding(bottom = 5.dp))
                        }
                        Surface(
                            color = if (hud.gear == 0) ErsGold else RacingScarlet,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (hud.gear == 0) "R" else "G${hud.gear}",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (hud.gear == 0) CarbonObsidian else TextPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    // ERS / DRS Energy Bar
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Bolt, null, tint = if (hud.isDrsActive) DrsCyan else ErsGold, modifier = Modifier.size(13.dp))
                        LinearProgressIndicator(
                            progress = { (hud.ersCharge / 100f).coerceIn(0f, 1f) },
                            color = if (hud.isDrsActive) DrsCyan else ErsGold,
                            trackColor = PaddockElevated,
                            modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp))
                        )
                        Text("${hud.ersCharge.toInt()}%", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }
            }

            // MULTI-TOUCH OVERLAY FOR ALL 6 CUSTOMIZABLE CONTROLS
            if (!hud.paused && !hud.finished) {
                ControlButtonId.entries.forEach { btnId ->
                    val cfg = controlLayout[btnId] ?: ControlButtonConfig(btnId)
                    val baseSizeDp = when (btnId) {
                        ControlButtonId.GAS -> 78.dp
                        ControlButtonId.BRAKE -> 70.dp
                        ControlButtonId.STEER_LEFT, ControlButtonId.STEER_RIGHT -> 74.dp
                        ControlButtonId.REVERSE -> 58.dp
                        ControlButtonId.DRS_BOOST -> 64.dp
                    }
                    val scaledSizePx = with(LocalDensity.current) { (baseSizeDp * cfg.scale).toPx() }
                    val cx = cfg.xFraction * wPx
                    val cy = cfg.yFraction * hPx
                    val pressed = pressedState[btnId] == true

                    TouchControlButton(
                        id = btnId,
                        pressed = pressed,
                        opacity = cfg.opacity,
                        modifier = Modifier
                            .offset { IntOffset((cx - scaledSizePx * 0.5f).roundToInt(), (cy - scaledSizePx * 0.5f).roundToInt()) }
                            .size(baseSizeDp * cfg.scale)
                            .testTag("ctrl_${btnId.name.lowercase()}")
                    )
                }

                // Single unified multi-touch hit-tester across the whole control area so sliding
                // or pressing 2–4 thumbs simultaneously NEVER cancels another button!
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 72.dp) // Leave top utility bar clicks unblocked!
                        .pointerInput(controlLayout, wPx, hPx) {
                            val topPadPx = 72.dp.toPx()
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val activeIds = HashSet<ControlButtonId>()
                                    for (change in event.changes) {
                                        if (!change.pressed) continue
                                        val px = change.position.x
                                        val py = change.position.y + topPadPx
                                        for (btnId in ControlButtonId.entries) {
                                            val cfg = controlLayout[btnId] ?: ControlButtonConfig(btnId)
                                            val baseDp = when (btnId) {
                                                ControlButtonId.GAS -> 78.dp
                                                ControlButtonId.BRAKE -> 70.dp
                                                ControlButtonId.STEER_LEFT, ControlButtonId.STEER_RIGHT -> 74.dp
                                                ControlButtonId.REVERSE -> 58.dp
                                                ControlButtonId.DRS_BOOST -> 64.dp
                                            }
                                            val hitR = (baseDp.toPx() * cfg.scale) * 0.68f
                                            val cx = cfg.xFraction * wPx
                                            val cy = cfg.yFraction * hPx
                                            val dx = px - cx
                                            val dy = py - cy
                                            if (dx * dx + dy * dy <= hitR * hitR) {
                                                activeIds.add(btnId)
                                            }
                                        }
                                    }
                                    inputState.steerLeft = ControlButtonId.STEER_LEFT in activeIds
                                    inputState.steerRight = ControlButtonId.STEER_RIGHT in activeIds
                                    inputState.gas = ControlButtonId.GAS in activeIds
                                    inputState.brake = ControlButtonId.BRAKE in activeIds
                                    inputState.reverse = ControlButtonId.REVERSE in activeIds
                                    inputState.drsBoost = ControlButtonId.DRS_BOOST in activeIds
                                    ControlButtonId.entries.forEach {
                                        pressedState[it] = it in activeIds
                                    }
                                }
                            }
                        }
                )
            }
        }

        // PAUSE MODAL
        if (hud.paused && !hud.finished) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CarbonObsidian.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = PaddockSlate,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.5.dp, HairlineSteel),
                    modifier = Modifier.width(340.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("RACE PAUSED", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        Text("Level ${hud.levelNumber} • ${hud.biome.displayName}", style = MaterialTheme.typography.labelSmall, color = DrsCyan)
                        Button(
                            onClick = onResume,
                            colors = ButtonDefaults.buttonColors(containerColor = RacingScarlet),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("pause_resume_button")
                        ) {
                            Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("RESUME", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onRestart,
                            border = BorderStroke(1.dp, HairlineSteel),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("pause_restart_button")
                        ) {
                            Icon(Icons.Default.Refresh, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("RESTART RACE", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        }
                        OutlinedButton(
                            onClick = onCustomizeControls,
                            border = BorderStroke(1.dp, DrsCyan.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("pause_controls_button")
                        ) {
                            Icon(Icons.Default.Tune, null, tint = DrsCyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("CUSTOMIZE CONTROLS", style = MaterialTheme.typography.labelLarge, color = DrsCyan)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onGarage,
                                border = BorderStroke(1.dp, HairlineSteel),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("GARAGE", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                            OutlinedButton(
                                onClick = onHome,
                                border = BorderStroke(1.dp, HairlineSteel),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Home, null, modifier = Modifier.size(14.dp), tint = TextPrimary)
                                Spacer(Modifier.width(4.dp))
                                Text("HOME", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }

        // POST-RACE SUMMARY MODAL
        if (hud.finished) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CarbonObsidian.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = PaddockSlate,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(2.dp, if (hud.position == 1) ErsGold else DrsCyan),
                    modifier = Modifier.width(400.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.EmojiEvents, null, tint = if (hud.position <= 3) ErsGold else TextSecondary, modifier = Modifier.size(30.dp))
                            Text(
                                text = "FINISH P${hud.position}",
                                style = MaterialTheme.typography.displayMedium,
                                color = if (hud.position == 1) ErsGold else TextPrimary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (i in 1..3) {
                                Icon(
                                    Icons.Default.Star,
                                    contentDescription = null,
                                    tint = if (i <= hud.finishStars) ErsGold else HairlineSteel,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            SummaryStat("TOTAL TIME", formatRaceTime(hud.raceTimeMs), TextPrimary)
                            SummaryStat("BEST LAP", hud.bestLapMs?.let { formatRaceTime(it) } ?: "--", DrsCyan)
                            SummaryStat("COINS", "+${hud.coinsEarned}", ErsGold)
                            SummaryStat("XP", "+${hud.xpEarned}", TrackGreen)
                        }
                        Button(
                            onClick = onNextLevel,
                            colors = ButtonDefaults.buttonColors(containerColor = RacingScarlet),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(vertical = 12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("finish_next_level_button")
                        ) {
                            Text("NEXT LEVEL (LV.${hud.levelNumber + 1})", style = MaterialTheme.typography.labelLarge)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onRestart,
                                border = BorderStroke(1.dp, HairlineSteel),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).testTag("finish_replay_button")
                            ) {
                                Text("REPLAY", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                            OutlinedButton(
                                onClick = onGarage,
                                border = BorderStroke(1.dp, HairlineSteel),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).testTag("finish_garage_button")
                            ) {
                                Text("GARAGE", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                            OutlinedButton(
                                onClick = onHome,
                                border = BorderStroke(1.dp, HairlineSteel),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).testTag("finish_home_button")
                            ) {
                                Text("HOME", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TouchControlButton(
    id: ControlButtonId,
    pressed: Boolean,
    opacity: Float,
    modifier: Modifier = Modifier,
    isSelectedInEditor: Boolean = false
) {
    val accent = when (id) {
        ControlButtonId.GAS -> TrackGreen
        ControlButtonId.BRAKE -> RacingScarlet
        ControlButtonId.REVERSE -> ErsGold
        ControlButtonId.DRS_BOOST -> DrsCyan
        ControlButtonId.STEER_LEFT, ControlButtonId.STEER_RIGHT -> TextPrimary
    }
    val shape = when (id) {
        ControlButtonId.BRAKE, ControlButtonId.DRS_BOOST -> RoundedCornerShape(16.dp)
        else -> CircleShape
    }
    Surface(
        color = if (pressed) accent.copy(alpha = 0.55f) else CarbonObsidian.copy(alpha = 0.62f),
        shape = shape,
        border = BorderStroke(
            width = if (isSelectedInEditor) 3.dp else if (pressed) 2.5.dp else 1.8.dp,
            color = if (isSelectedInEditor) ErsGold else accent.copy(alpha = if (pressed) 1f else 0.8f)
        ),
        modifier = modifier.alpha(opacity.coerceIn(0.30f, 1.0f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = id.displayLabel,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (pressed) CarbonObsidian else accent,
                fontSize = when (id) {
                    ControlButtonId.BRAKE -> 13.sp
                    ControlButtonId.DRS_BOOST -> 12.sp
                    else -> 22.sp
                }
            )
        }
    }
}

@Composable
private fun QuickHudChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        onClick = onClick,
        color = CarbonObsidian.copy(alpha = 0.78f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, HairlineSteel),
        modifier = Modifier.testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, null, tint = DrsCyan, modifier = Modifier.size(14.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
        }
    }
}

@Composable
private fun SummaryStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.titleMedium, color = color)
    }
}
