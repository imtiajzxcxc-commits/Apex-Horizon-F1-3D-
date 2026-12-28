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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.CarCatalog
import com.example.model.FriendsRoomState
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
fun FriendsRoomScreen(
    profile: PlayerProfile,
    roomState: FriendsRoomState,
    onCreateRoom: () -> Unit,
    onJoinRoom: (String) -> Unit,
    onInviteFriend: (String) -> Unit,
    onStartRace: () -> Unit,
    onBack: () -> Unit
) {
    var joinCodeInput by remember { mutableStateOf("") }
    var friendIdInput by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(CarbonObsidian, PaddockSlate, CarbonObsidian)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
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
                        modifier = Modifier.testTag("friends_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("BACK", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                    }
                    Column {
                        Text("FRIENDS ROOM", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        Text("Your ID: ${profile.userId}", style = MaterialTheme.typography.labelSmall, color = DrsCyan)
                    }
                }

                // Honest offline notice
                Surface(
                    color = ErsGold.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ErsGold.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.CloudOff, null, tint = ErsGold, modifier = Modifier.size(14.dp))
                        Text("Offline Mode • Local Rival Bots", style = MaterialTheme.typography.labelSmall, color = ErsGold)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                // Left Controls: Create / Join / Invite
                Surface(
                    color = PaddockSlate,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, HairlineSteel),
                    modifier = Modifier.weight(0.45f)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(14.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onCreateRoom,
                            colors = ButtonDefaults.buttonColors(containerColor = RacingScarlet),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().testTag("friends_create_room_button")
                        ) {
                            Icon(Icons.Default.AddCircle, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("CREATE PRIVATE ROOM", style = MaterialTheme.typography.labelLarge)
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = joinCodeInput,
                                onValueChange = { joinCodeInput = it.uppercase().take(8) },
                                label = { Text("Room Code") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    onJoinRoom(joinCodeInput)
                                    joinCodeInput = ""
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PaddockElevated, contentColor = DrsCyan),
                                border = BorderStroke(1.dp, DrsCyan.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("friends_join_button")
                            ) {
                                Text("JOIN", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = friendIdInput,
                                onValueChange = { friendIdInput = it.uppercase().take(10) },
                                label = { Text("Friend ID (AHF1-XXXX)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    onInviteFriend(friendIdInput)
                                    friendIdInput = ""
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PaddockElevated, contentColor = ErsGold),
                                border = BorderStroke(1.dp, ErsGold.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("friends_invite_button")
                            ) {
                                Icon(Icons.Default.PersonAdd, null, modifier = Modifier.size(16.dp))
                            }
                        }

                        Text(
                            text = "Note: Real-time remote multiplayer requires enabling Firebase or a backend server. Creating or joining a room here configures a custom offline grid with your chosen liveries.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                // Right Lobby Grid Roster
                Surface(
                    color = PaddockSlate,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, HairlineSteel),
                    modifier = Modifier.weight(0.55f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (roomState.isCreated) "ROOM CODE: ${roomState.roomCode}" else "STARTING GRID LOBBY",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (roomState.isCreated) DrsCyan else TextSecondary
                                )
                                Text("${roomState.members.size}/4 READY", style = MaterialTheme.typography.labelSmall, color = TrackGreen)
                            }
                            Text(roomState.statusMessage, style = MaterialTheme.typography.labelSmall, color = TextSecondary)

                            if (roomState.members.isEmpty()) {
                                Surface(
                                    color = PaddockElevated,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                                ) {
                                    Text(
                                        text = "Tap \"Create Private Room\" or join with a code to assemble your 4-car F1 grid.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary,
                                        modifier = Modifier.padding(18.dp)
                                    )
                                }
                            } else {
                                roomState.members.forEach { member ->
                                    val car = CarCatalog.byId(member.carId)
                                    Surface(
                                        color = PaddockElevated,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, if (member.isPlayer) DrsCyan else HairlineSteel),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(26.dp)
                                                        .background(Color(member.liveryColor), RoundedCornerShape(6.dp))
                                                        .border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(6.dp)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text("${member.driverNumber}", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                                }
                                                Column {
                                                    Text("${member.name}${if (member.isHost) " (HOST)" else ""}", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                                                    Text("${member.userId} • ${car.code}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                                }
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Icon(Icons.Default.CheckCircle, null, tint = TrackGreen, modifier = Modifier.size(16.dp))
                                                Text("READY", style = MaterialTheme.typography.labelSmall, color = TrackGreen)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                if (!roomState.isCreated) onCreateRoom()
                                onStartRace()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = TrackGreen, contentColor = CarbonObsidian),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("friends_start_race_button")
                        ) {
                            Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("START GRID RACE", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}
