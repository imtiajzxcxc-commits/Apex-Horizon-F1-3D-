package com.example.ui.screens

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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.CarCatalog
import com.example.model.PlayerProfile
import com.example.ui.theme.CarbonObsidian
import com.example.ui.theme.DrsCyan
import com.example.ui.theme.ErsGold
import com.example.ui.theme.HairlineSteel
import com.example.ui.theme.PaddockSlate
import com.example.ui.theme.RacingScarlet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TrackGreen

@Composable
fun HomeScreen(
    profile: PlayerProfile,
    isOnline: Boolean,
    isFullscreen: Boolean,
    onPlayClick: () -> Unit,
    onFriendsClick: () -> Unit,
    onProfileClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onSignInClick: () -> Unit,
    onFullscreenToggle: () -> Unit
) {
    val activeCar = CarCatalog.byId(profile.selectedCarId)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    0.0f to CarbonObsidian.copy(alpha = 0.88f),
                    0.46f to CarbonObsidian.copy(alpha = 0.42f),
                    1.0f to Color.Transparent
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        // TOP BAR
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Profile / User ID badge
            Surface(
                color = PaddockSlate.copy(alpha = 0.86f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, HairlineSteel),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onProfileClick)
                    .testTag("home_profile_badge")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(RacingScarlet, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Driver profile",
                            tint = TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = profile.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "${profile.userId} • ${profile.providerLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = DrsCyan
                        )
                    }
                }
            }

            // Right telemetry currency & settings controls
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HudPill(
                    icon = {
                        Icon(
                            imageVector = if (isOnline) Icons.Default.Wifi else Icons.Default.CloudOff,
                            contentDescription = "Network status",
                            tint = if (isOnline) TrackGreen else ErsGold,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    text = if (isOnline) "LOCAL" else "OFFLINE",
                    accent = if (isOnline) TrackGreen else ErsGold
                )
                HudPill(
                    icon = {
                        Icon(
                            imageVector = Icons.Default.MonetizationOn,
                            contentDescription = "Coins",
                            tint = ErsGold,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    text = "${profile.coins}",
                    accent = ErsGold
                )
                HudPill(
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "XP",
                            tint = DrsCyan,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    text = "LV.${profile.driverLevel} • ${profile.xp} XP",
                    accent = DrsCyan
                )
                IconButton(
                    onClick = onFullscreenToggle,
                    modifier = Modifier
                        .background(PaddockSlate.copy(alpha = 0.86f), RoundedCornerShape(10.dp))
                        .border(1.dp, HairlineSteel, RoundedCornerShape(10.dp))
                        .testTag("home_fullscreen_button")
                ) {
                    Icon(
                        imageVector = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                        contentDescription = "Toggle fullscreen",
                        tint = TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onSettingsClick,
                    modifier = Modifier
                        .background(PaddockSlate.copy(alpha = 0.86f), RoundedCornerShape(10.dp))
                        .border(1.dp, HairlineSteel, RoundedCornerShape(10.dp))
                        .testTag("home_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings and Sign-In",
                        tint = TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // HERO LOGO ON LEFT (Showroom F1 car shines on the right!)
        val isPreview = LocalInspectionMode.current
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .height(4.dp)
                        .background(RacingScarlet, RoundedCornerShape(2.dp))
                )
                Text(
                    text = "SEASON 2026 • ARCADE 3D",
                    style = MaterialTheme.typography.labelMedium,
                    color = DrsCyan
                )
            }
            AsyncImage(
                model = R.drawable.img_apex_logo,
                contentDescription = "Apex Horizon F1 logo",
                placeholder = if (isPreview) painterResource(R.drawable.img_apex_logo) else null,
                error = if (isPreview) painterResource(R.drawable.img_apex_logo) else null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .width(268.dp)
                    .aspectRatio(1672f / 941f)
                    .clip(RoundedCornerShape(14.dp))
                    .border(
                        width = 1.dp,
                        color = HairlineSteel.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .testTag("home_hero_logo")
            )
            Surface(
                color = PaddockSlate.copy(alpha = 0.72f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, HairlineSteel.copy(alpha = 0.8f))
            ) {
                Text(
                    text = "ACTIVE: ${activeCar.code} • ${activeCar.teamStyle.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        // BOTTOM NAVIGATION & PRIMARY PLAY CTA
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onFriendsClick,
                    border = BorderStroke(1.dp, HairlineSteel),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = PaddockSlate.copy(alpha = 0.86f),
                        contentColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier.testTag("home_friends_button")
                ) {
                    Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(18.dp), tint = DrsCyan)
                    Spacer(Modifier.width(8.dp))
                    Text("FRIENDS ROOM", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onProfileClick,
                    border = BorderStroke(1.dp, HairlineSteel),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = PaddockSlate.copy(alpha = 0.86f),
                        contentColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier.testTag("home_profile_button")
                ) {
                    Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(18.dp), tint = ErsGold)
                    Spacer(Modifier.width(8.dp))
                    Text("PROFILE", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onSignInClick,
                    border = BorderStroke(1.dp, HairlineSteel),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = PaddockSlate.copy(alpha = 0.86f),
                        contentColor = TextSecondary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier.testTag("home_signin_button")
                ) {
                    Text("SIGN IN", style = MaterialTheme.typography.labelLarge)
                }
            }

            Button(
                onClick = onPlayClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = RacingScarlet,
                    contentColor = TextPrimary
                ),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 34.dp, vertical = 14.dp),
                modifier = Modifier.testTag("home_play_button")
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "PLAY",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
                Spacer(Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
fun HudPill(
    icon: @Composable () -> Unit,
    text: String,
    accent: Color
) {
    Surface(
        color = PaddockSlate.copy(alpha = 0.86f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            icon()
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary
            )
        }
    }
}
