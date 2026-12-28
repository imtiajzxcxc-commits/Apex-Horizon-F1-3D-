package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.CarCatalog
import com.example.model.PlayerProfile
import com.example.model.formatRaceTime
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
fun ProfileScreen(
    profile: PlayerProfile,
    onBack: () -> Unit,
    onUpdateName: (String) -> Unit,
    onCopiedToast: (String) -> Unit,
    onOpenSignIn: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var editingName by remember { mutableStateOf(false) }
    var draftName by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_driver_helmet) else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(CarbonObsidian, PaddockSlate, CarbonObsidian)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = onBack,
                        border = BorderStroke(1.dp, HairlineSteel),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("profile_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("BACK", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    }
                    Text("DRIVER PROFILE", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                }

                OutlinedButton(
                    onClick = onOpenSignIn,
                    border = BorderStroke(1.dp, DrsCyan.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("profile_account_button")
                ) {
                    Text("ACCOUNT / SIGN IN", style = MaterialTheme.typography.labelSmall, color = DrsCyan)
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Left Driver Card
                Surface(
                    color = PaddockSlate,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, HairlineSteel),
                    modifier = Modifier.weight(0.45f)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(CircleShape)
                                .border(2.5.dp, RacingScarlet, CircleShape)
                        ) {
                            AsyncImage(
                                model = R.drawable.img_driver_helmet,
                                contentDescription = "Driver helmet avatar",
                                placeholder = previewPainter,
                                error = previewPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        if (editingName) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = draftName,
                                    onValueChange = { draftName = it.take(18) },
                                    singleLine = true,
                                    label = { Text("Driver Name") },
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        onUpdateName(draftName)
                                        editingName = false
                                    }
                                ) {
                                    Icon(Icons.Default.Save, "Save name", tint = TrackGreen)
                                }
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(profile.displayName, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                                IconButton(onClick = { editingName = true }) {
                                    Icon(Icons.Default.Edit, "Edit name", tint = TextSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        Surface(
                            color = ErsGold.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, ErsGold)
                        ) {
                            Text(
                                text = "${profile.providerLabel} • OFFLINE-FIRST",
                                style = MaterialTheme.typography.labelSmall,
                                color = ErsGold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        // Shareable User ID
                        Surface(
                            color = PaddockElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, DrsCyan.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("SHAREABLE USER ID", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    Text(profile.userId, style = MaterialTheme.typography.titleMedium, color = DrsCyan)
                                }
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(profile.userId))
                                        onCopiedToast("User ID ${profile.userId} copied!")
                                    },
                                    modifier = Modifier.testTag("profile_copy_id_button")
                                ) {
                                    Icon(Icons.Default.ContentCopy, "Copy User ID", tint = DrsCyan, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                // Right Career Telemetry Stats
                Column(
                    modifier = Modifier.weight(0.55f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // XP Bar Card
                    Surface(
                        color = PaddockSlate,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, HairlineSteel),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("DRIVER LEVEL ${profile.driverLevel}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("${profile.xp} TOTAL XP", style = MaterialTheme.typography.labelMedium, color = DrsCyan)
                            }
                            LinearProgressIndicator(
                                progress = { profile.levelProgressFraction },
                                color = DrsCyan,
                                trackColor = PaddockElevated,
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }

                    // 2x3 Stats Grid
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CareerStatCard("WINS", "${profile.wins}", Icons.Default.EmojiEvents, ErsGold, Modifier.weight(1f))
                        CareerStatCard("PODIUMS", "${profile.podiums}", Icons.Default.Flag, TrackGreen, Modifier.weight(1f))
                        CareerStatCard("RACES", "${profile.racesCompleted}", Icons.Default.Speed, DrsCyan, Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CareerStatCard("CARS", "${profile.unlockedCarIds.size}/${CarCatalog.ALL.size}", Icons.Default.DirectionsCar, RacingScarlet, Modifier.weight(1f))
                        CareerStatCard("BEST LAP", profile.bestLapOverallMs?.let { formatRaceTime(it) } ?: "--:--", Icons.Default.Timer, DrsCyan, Modifier.weight(1f))
                        CareerStatCard("LEVEL", "${profile.highestUnlockedLevel}", Icons.Default.Flag, ErsGold, Modifier.weight(1f))
                    }

                    // Local Sync Queue Status
                    Surface(
                        color = PaddockSlate,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, HairlineSteel),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.CloudQueue, null, tint = DrsCyan, modifier = Modifier.size(20.dp))
                            Column(Modifier.weight(1f)) {
                                Text("OFFLINE SYNC QUEUE", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                                Text(
                                    "${profile.pendingSyncCount} local events saved safely on device",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CareerStatCard(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    modifier: Modifier
) {
    Surface(
        color = PaddockSlate,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, HairlineSteel),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}
