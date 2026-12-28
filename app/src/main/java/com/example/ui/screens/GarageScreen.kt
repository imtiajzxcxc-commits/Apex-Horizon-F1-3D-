package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game3d.RaceInputState
import com.example.model.CarCatalog
import com.example.model.CarConfig
import com.example.model.PlayerProfile
import com.example.model.TireCompound
import com.example.model.TrailStyle
import com.example.model.upgradeCost
import com.example.ui.theme.CarbonObsidian
import com.example.ui.theme.DrsCyan
import com.example.ui.theme.ErsGold
import com.example.ui.theme.HairlineSteel
import com.example.ui.theme.PaddockElevated
import com.example.ui.theme.PaddockSlate
import com.example.ui.theme.RacingScarlet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrackGreen

@Composable
fun GarageScreen(
    profile: PlayerProfile,
    activeConfig: CarConfig,
    inputState: RaceInputState,
    onBack: () -> Unit,
    onContinueToLevels: () -> Unit,
    onSelectOrUnlockCar: (String) -> Unit,
    onCustomize: ((CarConfig) -> CarConfig) -> Unit,
    onCycleFinish: () -> Unit,
    onSelectTrail: (TrailStyle) -> Unit,
    onUpgradeStat: (String) -> Unit,
    onSelectOrBuyTire: (TireCompound) -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0=Cars, 1=Livery, 2=Tuning
    val blueprint = CarCatalog.byId(profile.selectedCarId)
    val stats = activeConfig.effectiveStats(blueprint)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Left interactive 3D turntable touch zone
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(end = 330.dp)
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        inputState.applyGarageDrag(pan.x, pan.y)
                        if (zoom != 1f) inputState.applyGarageZoom(zoom)
                    }
                }
        ) {
            // Top bar on left over turntable
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(
                    onClick = onBack,
                    border = BorderStroke(1.dp, HairlineSteel),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = PaddockSlate.copy(alpha = 0.85f),
                        contentColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("garage_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("BACK", style = MaterialTheme.typography.labelLarge)
                }
                HudPill(
                    icon = { Icon(Icons.Default.MonetizationOn, null, tint = ErsGold, modifier = Modifier.size(15.dp)) },
                    text = "${profile.coins}",
                    accent = ErsGold
                )
            }

            // Car title & DRS flap test toggle at bottom-left
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "DRAG TO ROTATE • PINCH TO ZOOM",
                    style = MaterialTheme.typography.labelSmall,
                    color = DrsCyan
                )
                Text(
                    text = blueprint.name.uppercase(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = PaddockSlate.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, HairlineSteel)
                    ) {
                        Text(
                            text = "#${activeConfig.driverNumber} • ${activeConfig.finishStyle.label.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                    Surface(
                        color = if (inputState.garageTestDrs) DrsCyan.copy(alpha = 0.25f) else PaddockSlate.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (inputState.garageTestDrs) DrsCyan else HairlineSteel),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { inputState.garageTestDrs = !inputState.garageTestDrs }
                            .testTag("garage_drs_test_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Speed, null, tint = DrsCyan, modifier = Modifier.size(14.dp))
                            Text("TEST DRS", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        }
                    }
                }
            }
        }

        // Right customization panel
        Surface(
            color = CarbonObsidian.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, HairlineSteel),
            shape = RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp),
            modifier = Modifier
                .width(332.dp)
                .fillMaxHeight()
                .align(Alignment.CenterEnd)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
            ) {
                Text(
                    text = "GARAGE & PADDOCK",
                    style = MaterialTheme.typography.titleMedium,
                    color = RacingScarlet
                )
                Spacer(Modifier.height(8.dp))

                // Tab bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GarageTabButton(0, activeTab, "CARS", Icons.Default.DirectionsCar, Modifier.weight(1f)) { activeTab = 0 }
                    GarageTabButton(1, activeTab, "LIVERY", Icons.Default.Palette, Modifier.weight(1f)) { activeTab = 1 }
                    GarageTabButton(2, activeTab, "TUNING", Icons.Default.Build, Modifier.weight(1f)) { activeTab = 2 }
                }
                Spacer(Modifier.height(10.dp))

                // Scrollable panel content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (activeTab) {
                        0 -> {
                            CarCatalog.ALL.forEach { car ->
                                val unlocked = car.id in profile.unlockedCarIds
                                val selected = car.id == profile.selectedCarId
                                Surface(
                                    color = if (selected) PaddockElevated else PaddockSlate,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) RacingScarlet else HairlineSteel
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectOrUnlockCar(car.id) }
                                        .testTag("garage_car_${car.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .background(Color(car.defaultBodyColor), RoundedCornerShape(6.dp))
                                                    .border(1.dp, Color(car.defaultAccentColor), RoundedCornerShape(6.dp))
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Column {
                                                Text(car.code, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                                Text(car.specialty, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                            }
                                        }
                                        if (selected) {
                                            Icon(Icons.Default.Check, "Equipped", tint = TrackGreen, modifier = Modifier.size(18.dp))
                                        } else if (!unlocked) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Icon(Icons.Default.Lock, "Locked", tint = ErsGold, modifier = Modifier.size(14.dp))
                                                Text("${car.unlockCoins}", style = MaterialTheme.typography.labelMedium, color = ErsGold)
                                            }
                                        } else {
                                            Text("EQUIP", style = MaterialTheme.typography.labelSmall, color = DrsCyan)
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            StatBar("TOP SPEED", stats.topSpeed / 112f, RacingScarlet)
                            StatBar("ACCELERATION", stats.acceleration / 112f, ErsGold)
                            StatBar("DOWNFORCE", stats.downforce / 112f, DrsCyan)
                            StatBar("ERS RECHARGE", stats.ersRecharge / 116f, TrackGreen)
                        }
                        1 -> {
                            Text("BODY LIVERY", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            ColorSwatchRow(CarCatalog.LIVERY_COLORS, activeConfig.bodyColor) { c ->
                                onCustomize { it.copy(bodyColor = c) }
                            }
                            Text("WING & ENDPLATES", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            ColorSwatchRow(CarCatalog.WING_COLORS, activeConfig.wingColor) { c ->
                                onCustomize { it.copy(wingColor = c) }
                            }
                            Text("ACCENT & HALO STRIPE", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            ColorSwatchRow(CarCatalog.WING_COLORS, activeConfig.accentColor) { c ->
                                onCustomize { it.copy(accentColor = c) }
                            }
                            Text("WHEEL RIM COVERS", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            ColorSwatchRow(CarCatalog.WING_COLORS, activeConfig.rimColor) { c ->
                                onCustomize { it.copy(rimColor = c) }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("PAINT FINISH", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Surface(
                                    color = PaddockElevated,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, DrsCyan),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(onClick = onCycleFinish)
                                ) {
                                    Text(
                                        activeConfig.finishStyle.label.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DrsCyan,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            Text("EXHAUST / DRS TRAIL", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                TrailStyle.entries.forEach { t ->
                                    val sel = activeConfig.trailStyle == t
                                    Surface(
                                        color = if (sel) Color(t.colorHex).copy(alpha = 0.25f) else PaddockSlate,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, if (sel) Color(t.colorHex) else HairlineSteel),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onSelectTrail(t) }
                                    ) {
                                        Text(
                                            t.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextPrimary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                            Text("DRIVER NUMBER", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CarCatalog.DRIVER_NUMBERS.forEach { num ->
                                    val sel = activeConfig.driverNumber == num
                                    Surface(
                                        color = if (sel) RacingScarlet else PaddockSlate,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, if (sel) RacingScarlet else HairlineSteel),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onCustomize { it.copy(driverNumber = num) } }
                                    ) {
                                        Text(
                                            "#$num",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextPrimary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                        else -> {
                            UpgradeRow("POWER UNIT", "Top Speed", activeConfig.powerLevel) { onUpgradeStat("power") }
                            UpgradeRow("AERO / WINGS", "Cornering Grip", activeConfig.aeroLevel) { onUpgradeStat("aero") }
                            UpgradeRow("ERS BATTERY", "Boost & Recharge", activeConfig.ersLevel) { onUpgradeStat("ers") }
                            Spacer(Modifier.height(4.dp))
                            Text("TIRE COMPOUND", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            TireCompound.entries.forEach { tire ->
                                val owned = tire in activeConfig.ownedTires
                                val equipped = tire == activeConfig.tireCompound
                                Surface(
                                    color = if (equipped) PaddockElevated else PaddockSlate,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, if (equipped) Color(tire.sidewallColor) else HairlineSteel),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onSelectOrBuyTire(tire) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .border(3.dp, Color(tire.sidewallColor), CircleShape)
                                            )
                                            Text(tire.label, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                                        }
                                        Text(
                                            text = if (equipped) "ON" else if (owned) "EQUIP" else "${tire.costCoins} C",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (equipped) TrackGreen else if (owned) DrsCyan else ErsGold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onContinueToLevels,
                    colors = ButtonDefaults.buttonColors(containerColor = RacingScarlet, contentColor = TextPrimary),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("garage_select_level_button")
                ) {
                    Text("NEXT: SELECT LEVEL", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun GarageTabButton(
    index: Int,
    selectedIndex: Int,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val selected = index == selectedIndex
    Surface(
        color = if (selected) RacingScarlet else PaddockSlate,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (selected) RacingScarlet else HairlineSteel),
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = TextPrimary, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
        }
    }
}

@Composable
private fun ColorSwatchRow(colors: List<Long>, selected: Long, onPick: (Long) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        colors.forEach { hex ->
            val isSel = hex == selected
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color(hex))
                    .border(if (isSel) 2.5.dp else 1.dp, if (isSel) Color.White else HairlineSteel, CircleShape)
                    .clickable { onPick(hex) }
            )
        }
    }
}

@Composable
private fun StatBar(label: String, fraction: Float, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text("${(fraction * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = color)
        }
        LinearProgressIndicator(
            progress = { fraction.coerceIn(0f, 1f) },
            color = color,
            trackColor = PaddockElevated,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
        )
    }
}

@Composable
private fun UpgradeRow(title: String, subtitle: String, level: Int, onUpgrade: () -> Unit) {
    val cost = upgradeCost(level)
    Surface(
        color = PaddockSlate,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, HairlineSteel),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text("$title  •  LV.$level/5", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (i in 1..5) {
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height(4.dp)
                                .background(if (i <= level) DrsCyan else PaddockElevated, RoundedCornerShape(2.dp))
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onUpgrade,
                enabled = level < 5,
                colors = ButtonDefaults.buttonColors(containerColor = ErsGold, contentColor = CarbonObsidian),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(if (level >= 5) "MAX" else "$cost C", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
