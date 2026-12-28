package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.PlayerProfile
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
fun SettingsDialog(
    profile: PlayerProfile,
    onCycleGraphics: () -> Unit,
    onCycleCamera: () -> Unit,
    onToggleSound: () -> Unit,
    onCustomizeControls: () -> Unit,
    onOpenSignIn: () -> Unit,
    onDismiss: () -> Unit
) {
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
            modifier = Modifier.width(420.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("SETTINGS", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, "Close settings", tint = TextSecondary)
                    }
                }

                SettingRow("GRAPHICS QUALITY", profile.graphicsQuality.label, Icons.Default.GraphicEq, DrsCyan, onCycleGraphics)
                SettingRow("CAMERA MODE", profile.cameraMode.label, Icons.Default.Videocam, ErsGold, onCycleCamera)
                SettingRow(
                    "ENGINE & SFX AUDIO",
                    if (profile.soundEnabled) "ON" else "MUTED",
                    if (profile.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                    if (profile.soundEnabled) TrackGreen else TextSecondary,
                    onToggleSound
                )

                Button(
                    onClick = {
                        onDismiss()
                        onCustomizeControls()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PaddockElevated, contentColor = DrsCyan),
                    border = BorderStroke(1.dp, DrsCyan.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("settings_customize_controls")
                ) {
                    Icon(Icons.Default.Tune, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("CUSTOMIZE TOUCH CONTROLS", style = MaterialTheme.typography.labelLarge)
                }

                Button(
                    onClick = {
                        onDismiss()
                        onOpenSignIn()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RacingScarlet),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("settings_signin_button")
                ) {
                    Icon(Icons.Default.Person, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("ACCOUNT & SIGN-IN", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun SettingRow(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = PaddockElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, HairlineSteel),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
                Text(label, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
            }
            Text(value, style = MaterialTheme.typography.labelMedium, color = accent)
        }
    }
}

@Composable
fun SignInDialog(
    profile: PlayerProfile,
    onCloudNoticeToast: (String) -> Unit,
    onResetGuest: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CarbonObsidian.copy(alpha = 0.78f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = PaddockSlate,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.5.dp, HairlineSteel),
            modifier = Modifier.width(440.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("DRIVER ACCOUNT", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, "Close", tint = TextSecondary)
                    }
                }

                Surface(
                    color = ErsGold.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ErsGold.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Info, null, tint = ErsGold, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Cloud OAuth (Google / Facebook) requires enabling Firebase or a backend server. All progress is safely saved locally in Guest Mode (${profile.pendingSyncCount} pending events).",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary
                        )
                    }
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = TrackGreen, contentColor = CarbonObsidian),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("signin_guest_button")
                ) {
                    Text("CONTINUE AS GUEST (${profile.userId})", style = MaterialTheme.typography.labelLarge)
                }

                OutlinedButton(
                    onClick = { onCloudNoticeToast("Google Sign-In requires enabling Firebase backend setup.") },
                    border = BorderStroke(1.dp, DrsCyan.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("CONTINUE WITH GMAIL (OFFLINE UNAVAILABLE)", style = MaterialTheme.typography.labelSmall, color = DrsCyan)
                }

                OutlinedButton(
                    onClick = { onCloudNoticeToast("Facebook Login is not configured in this offline build.") },
                    border = BorderStroke(1.dp, HairlineSteel),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("CONTINUE WITH FACEBOOK (UNCONFIGURED)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }

                Spacer(Modifier.height(2.dp))
                OutlinedButton(
                    onClick = {
                        onResetGuest()
                        onDismiss()
                    },
                    border = BorderStroke(1.dp, RacingScarlet.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Refresh, null, tint = RacingScarlet, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("SWITCH / RESET GUEST PROFILE", style = MaterialTheme.typography.labelSmall, color = RacingScarlet)
                }
            }
        }
    }
}

@Composable
fun PortraitGuardOverlay() {
    val inf = rememberInfiniteTransition(label = "rotatePhone")
    val angle by inf.animateFloat(
        initialValue = 0f,
        targetValue = 90f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "angle"
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CarbonObsidian)
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.ScreenRotation,
                contentDescription = "Rotate phone to landscape",
                tint = RacingScarlet,
                modifier = Modifier
                    .size(64.dp)
                    .rotate(angle)
            )
            Text(
                text = "Please rotate your phone to Landscape to play",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Apex Horizon F1 3D is locked to wide horizontal racing view.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}
