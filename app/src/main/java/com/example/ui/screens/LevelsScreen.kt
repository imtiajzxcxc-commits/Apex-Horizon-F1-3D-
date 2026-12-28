package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.Biome
import com.example.model.LevelInfo
import com.example.model.formatRaceTime
import com.example.ui.theme.CarbonObsidian
import com.example.ui.theme.DrsCyan
import com.example.ui.theme.ErsGold
import com.example.ui.theme.HairlineSteel
import com.example.ui.theme.PaddockElevated
import com.example.ui.theme.PaddockSlate
import com.example.ui.theme.RacingScarlet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun LevelsScreen(
    levels: List<LevelInfo>,
    highestUnlockedLevel: Int,
    selectedFilter: Biome?,
    onFilterSelected: (Biome?) -> Unit,
    onSelectLevel: (Int) -> Unit,
    onLoadMore: () -> Unit,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(CarbonObsidian, PaddockSlate, CarbonObsidian)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header + Biome Tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = onBack,
                        border = BorderStroke(1.dp, HairlineSteel),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = PaddockSlate,
                            contentColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("levels_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("BACK", style = MaterialTheme.typography.labelLarge)
                    }
                    Column {
                        Text("GRAND PRIX ROADMAP", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        Text("Endless procedural circuits • Next: Level $highestUnlockedLevel", style = MaterialTheme.typography.labelSmall, color = DrsCyan)
                    }
                }

                // Biome Filter Tabs
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterTab("ALL", selectedFilter == null, RacingScarlet) { onFilterSelected(null) }
                    Biome.entries.forEach { b ->
                        FilterTab(b.shortName, selectedFilter == b, Color(b.accentColor)) { onFilterSelected(b) }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Horizontal/Grid Roadmap
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 195.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(levels, key = { it.levelNumber }) { lvl ->
                    LevelCard(
                        level = lvl,
                        isCurrent = lvl.levelNumber == highestUnlockedLevel,
                        onClick = { if (lvl.unlocked) onSelectLevel(lvl.levelNumber) }
                    )
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Button(
                            onClick = onLoadMore,
                            colors = ButtonDefaults.buttonColors(containerColor = PaddockElevated, contentColor = DrsCyan),
                            border = BorderStroke(1.dp, DrsCyan.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("levels_load_more_button")
                        ) {
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("LOAD MORE CIRCUITS", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterTab(label: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Surface(
        color = if (selected) accent.copy(alpha = 0.25f) else PaddockSlate,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (selected) accent else HairlineSteel),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) TextPrimary else TextSecondary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun LevelCard(
    level: LevelInfo,
    isCurrent: Boolean,
    onClick: () -> Unit
) {
    val imgRes = when (level.biome) {
        Biome.FOREST -> R.drawable.img_biome_forest
        Biome.DESERT -> R.drawable.img_biome_desert
        Biome.SNOW -> R.drawable.img_biome_snow
    }
    val previewPainter = if (LocalInspectionMode.current) painterResource(imgRes) else null
    val borderCol = when {
        isCurrent -> RacingScarlet
        level.unlocked -> Color(level.biome.accentColor).copy(alpha = 0.65f)
        else -> HairlineSteel
    }

    Surface(
        color = PaddockSlate,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(if (isCurrent) 2.dp else 1.dp, borderCol),
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = level.unlocked, onClick = onClick)
            .testTag("level_card_${level.levelNumber}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
            ) {
                AsyncImage(
                    model = imgRes,
                    contentDescription = level.biome.displayName,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, CarbonObsidian.copy(alpha = if (level.unlocked) 0.72f else 0.88f))
                            )
                        )
                )
                Surface(
                    color = Color(level.biome.accentColor).copy(alpha = 0.90f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                ) {
                    Text(
                        text = level.biome.shortName,
                        style = MaterialTheme.typography.labelSmall,
                        color = CarbonObsidian,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (isCurrent) {
                    Surface(
                        color = RacingScarlet,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = "CURRENT",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                } else if (!level.unlocked) {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = "Locked",
                        tint = TextSecondary,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(28.dp)
                    )
                }
                Text(
                    text = "LEVEL ${level.levelNumber}",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(level.name, style = MaterialTheme.typography.labelMedium, color = if (level.unlocked) TextPrimary else TextMuted)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        for (i in 1..3) {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = null,
                                tint = if (i <= level.stars) ErsGold else HairlineSteel,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Default.Flag, null, tint = TextSecondary, modifier = Modifier.size(12.dp))
                        Text("${level.laps} LAPS", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = level.bestTimeMs?.let { "BEST ${formatRaceTime(it)}" } ?: "TARGET ${formatRaceTime(level.targetTimeMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (level.bestTimeMs != null) DrsCyan else TextMuted
                    )
                    if (level.unlocked) {
                        Icon(Icons.Default.PlayArrow, "Start Race", tint = RacingScarlet, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
