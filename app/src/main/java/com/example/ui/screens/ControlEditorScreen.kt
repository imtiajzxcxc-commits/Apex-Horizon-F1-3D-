package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.model.ControlButtonConfig
import com.example.model.ControlButtonId
import com.example.model.defaultControlLayout
import com.example.ui.theme.CarbonObsidian
import com.example.ui.theme.DrsCyan
import com.example.ui.theme.ErsGold
import com.example.ui.theme.HairlineSteel
import com.example.ui.theme.PaddockSlate
import com.example.ui.theme.RacingScarlet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun ControlEditorScreen(
    initialLayout: Map<ControlButtonId, ControlButtonConfig>,
    onSave: (Map<ControlButtonId, ControlButtonConfig>) -> Unit,
    onResetDefault: () -> Unit,
    onBack: () -> Unit
) {
    var draft by remember(initialLayout) { mutableStateOf(initialLayout.toMutableMap()) }
    var selectedId by remember { mutableStateOf(ControlButtonId.GAS) }
    val selectedCfg = draft[selectedId] ?: ControlButtonConfig(selectedId)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(CarbonObsidian.copy(alpha = 0.88f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val density = LocalDensity.current
        val wPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val hPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        // Subtle grid guide lines
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 48.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawLine(HairlineSteel.copy(alpha = 0.25f), androidx.compose.ui.geometry.Offset(x, 0f), androidx.compose.ui.geometry.Offset(x, size.height), 1f)
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(HairlineSteel.copy(alpha = 0.25f), androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(size.width, y), 1f)
                y += step
            }
        }

        // Top toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onBack,
                    border = BorderStroke(1.dp, HairlineSteel),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("editor_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("BACK", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                }
                Column {
                    Text("CUSTOMIZE CONTROLS", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text("Drag any button • Tap to resize & adjust opacity", style = MaterialTheme.typography.labelSmall, color = DrsCyan)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        draft = defaultControlLayout().toMutableMap()
                        onResetDefault()
                    },
                    border = BorderStroke(1.dp, ErsGold),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("editor_reset_button")
                ) {
                    Icon(Icons.Default.RestartAlt, null, tint = ErsGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("RESET", style = MaterialTheme.typography.labelSmall, color = ErsGold)
                }
                Button(
                    onClick = { onSave(draft) },
                    colors = ButtonDefaults.buttonColors(containerColor = RacingScarlet),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("editor_save_button")
                ) {
                    Icon(Icons.Default.Save, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("SAVE LAYOUT", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // Center Sliders Card for Selected Button
        Surface(
            color = PaddockSlate.copy(alpha = 0.94f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, HairlineSteel),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 64.dp)
                .width(340.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "SELECTED: ${selectedId.name.replace('_', ' ')}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ErsGold
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("SIZE ${(selectedCfg.scale * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = TextSecondary, modifier = Modifier.width(68.dp))
                    Slider(
                        value = selectedCfg.scale,
                        onValueChange = { s ->
                            val next = draft.toMutableMap()
                            next[selectedId] = selectedCfg.copy(scale = s.coerceIn(0.70f, 1.50f))
                            draft = next
                        },
                        valueRange = 0.70f..1.50f,
                        colors = SliderDefaults.colors(thumbColor = DrsCyan, activeTrackColor = DrsCyan),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("OPACITY ${(selectedCfg.opacity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = TextSecondary, modifier = Modifier.width(78.dp))
                    Slider(
                        value = selectedCfg.opacity,
                        onValueChange = { op ->
                            val next = draft.toMutableMap()
                            next[selectedId] = selectedCfg.copy(opacity = op.coerceIn(0.30f, 1.00f))
                            draft = next
                        },
                        valueRange = 0.30f..1.00f,
                        colors = SliderDefaults.colors(thumbColor = ErsGold, activeTrackColor = ErsGold),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Draggable control buttons
        ControlButtonId.entries.forEach { btnId ->
            val cfg = draft[btnId] ?: ControlButtonConfig(btnId)
            val baseDp = when (btnId) {
                ControlButtonId.GAS -> 78.dp
                ControlButtonId.BRAKE -> 70.dp
                ControlButtonId.STEER_LEFT, ControlButtonId.STEER_RIGHT -> 74.dp
                ControlButtonId.REVERSE -> 58.dp
                ControlButtonId.DRS_BOOST -> 64.dp
            }
            val sizePx = with(density) { (baseDp * cfg.scale).toPx() }
            val cx = cfg.xFraction * wPx
            val cy = cfg.yFraction * hPx

            TouchControlButton(
                id = btnId,
                pressed = false,
                opacity = cfg.opacity,
                isSelectedInEditor = btnId == selectedId,
                modifier = Modifier
                    .offset { IntOffset((cx - sizePx * 0.5f).roundToInt(), (cy - sizePx * 0.5f).roundToInt()) }
                    .size(baseDp * cfg.scale)
                    .pointerInput(btnId) {
                        detectTapGestures { selectedId = btnId }
                    }
                    .pointerInput(btnId, wPx, hPx) {
                        detectDragGestures(
                            onDragStart = { selectedId = btnId }
                        ) { change, dragAmount ->
                            change.consume()
                            val cur = draft[btnId] ?: ControlButtonConfig(btnId)
                            val nx = (cur.xFraction + dragAmount.x / wPx).coerceIn(0.06f, 0.94f)
                            val ny = (cur.yFraction + dragAmount.y / hPx).coerceIn(0.28f, 0.91f)
                            val next = draft.toMutableMap()
                            next[btnId] = cur.copy(xFraction = nx, yFraction = ny)
                            draft = next
                        }
                    }
                    .testTag("editor_btn_${btnId.name.lowercase()}")
            )
        }
    }
}
