package com.example.model

import androidx.compose.ui.graphics.Color
import kotlin.math.max

enum class AppScreen {
    HOME,
    GARAGE,
    LEVELS,
    RACE,
    CONTROL_EDITOR,
    PROFILE,
    FRIENDS_ROOM
}

enum class Biome(
    val displayName: String,
    val shortName: String,
    val accentColor: Long
) {
    FOREST("Forest GP", "FOREST", 0xFF2ECC71),
    DESERT("Desert GP", "DESERT", 0xFFFF9100),
    SNOW("Snow Mountains GP", "SNOW", 0xFF64D2FF)
}

enum class GraphicsQuality(val label: String, val drawDistance: Float, val particleCount: Int, val enableShadows: Boolean) {
    LOW("LOW", 130f, 36, false),
    MEDIUM("MED", 210f, 75, true),
    HIGH("HIGH", 310f, 130, true)
}

enum class CameraMode(val label: String) {
    CHASE_FAR("CHASE FAR"),
    CHASE_CLOSE("CHASE CLOSE"),
    COCKPIT_TCAM("T-CAM")
}

enum class TireCompound(
    val label: String,
    val shortLabel: String,
    val sidewallColor: Long,
    val dryGripBonus: Float,
    val snowGripBonus: Float,
    val costCoins: Int
) {
    SOFT("Soft Slick", "SOFT", 0xFFFF2D20, 0.18f, -0.08f, 0),
    MEDIUM("Medium Slick", "MED", 0xFFFFD600, 0.12f, -0.03f, 250),
    HARD("Hard Endurance", "HARD", 0xFFF2F5FA, 0.08f, 0.0f, 300),
    SNOW_WET("Snow-Wet Tread", "WET", 0xFF00B8FF, 0.05f, 0.28f, 450)
}

enum class TrailStyle(val label: String, val colorHex: Long) {
    CYAN_DRS("DRS Cyan", 0xFF00E5FF),
    GOLD_ERS("ERS Gold", 0xFFFFB300),
    SCARLET_SPARK("Scarlet", 0xFFFF2D20),
    EMERALD_PULSE("Emerald", 0xFF00E676)
}

enum class FinishStyle(val label: String, val shininess: Float, val metallicMix: Float) {
    METALLIC("Metallic", 64f, 0.7f),
    MATTE("Matte", 10f, 0.12f)
}

data class CarBlueprint(
    val id: String,
    val code: String,
    val name: String,
    val teamStyle: String,
    val specialty: String,
    val unlockCoins: Int,
    val unlockXp: Int,
    val baseTopSpeed: Float,       // normalized 0..100 display, scaled in physics
    val baseAcceleration: Float,
    val baseDownforce: Float,
    val baseErsRecharge: Float,
    val defaultBodyColor: Long,
    val defaultAccentColor: Long,
    val defaultWingColor: Long,
    val defaultRimColor: Long,
    val defaultNumber: Int
)

object CarCatalog {
    val ALL: List<CarBlueprint> = listOf(
        CarBlueprint(
            id = "rb20",
            code = "RB20",
            name = "Apex Bull RB20",
            teamStyle = "High Downforce",
            specialty = "Cornering & Grip",
            unlockCoins = 0,
            unlockXp = 0,
            baseTopSpeed = 84f,
            baseAcceleration = 86f,
            baseDownforce = 95f,
            baseErsRecharge = 82f,
            defaultBodyColor = 0xFF14224A,
            defaultAccentColor = 0xFFFF1E2D,
            defaultWingColor = 0xFFFFC800,
            defaultRimColor = 0xFFE6ECFF,
            defaultNumber = 1
        ),
        CarBlueprint(
            id = "sf24",
            code = "SF-24",
            name = "Scuderia Corsa SF-24",
            teamStyle = "High Acceleration",
            specialty = "Balanced Rocket",
            unlockCoins = 700,
            unlockXp = 150,
            baseTopSpeed = 88f,
            baseAcceleration = 94f,
            baseDownforce = 86f,
            baseErsRecharge = 84f,
            defaultBodyColor = 0xFFD9141E,
            defaultAccentColor = 0xFFFFD100,
            defaultWingColor = 0xFF181C24,
            defaultRimColor = 0xFFFFD100,
            defaultNumber = 16
        ),
        CarBlueprint(
            id = "w15",
            code = "W15",
            name = "Silver Arrow W15",
            teamStyle = "ERS Efficiency",
            specialty = "Stable & Boost",
            unlockCoins = 1100,
            unlockXp = 300,
            baseTopSpeed = 87f,
            baseAcceleration = 85f,
            baseDownforce = 89f,
            baseErsRecharge = 96f,
            defaultBodyColor = 0xFF9DA7B4,
            defaultAccentColor = 0xFF00D2BE,
            defaultWingColor = 0xFF14181F,
            defaultRimColor = 0xFF00D2BE,
            defaultNumber = 44
        ),
        CarBlueprint(
            id = "mcl38",
            code = "MCL38",
            name = "Papaya Aero MCL38",
            teamStyle = "Top Speed Aero",
            specialty = "Straight-Line Pace",
            unlockCoins = 1500,
            unlockXp = 450,
            baseTopSpeed = 96f,
            baseAcceleration = 88f,
            baseDownforce = 87f,
            baseErsRecharge = 86f,
            defaultBodyColor = 0xFFFF7A00,
            defaultAccentColor = 0xFF141820,
            defaultWingColor = 0xFF1B2230,
            defaultRimColor = 0xFF47C7FC,
            defaultNumber = 4
        )
    )

    fun byId(id: String): CarBlueprint = ALL.firstOrNull { it.id == id } ?: ALL.first()

    val LIVERY_COLORS: List<Long> = listOf(
        0xFF14224A, 0xFFD9141E, 0xFF9DA7B4, 0xFFFF7A00,
        0xFF0B6E4F, 0xFF00B4D8, 0xFF6B21A8, 0xFF181C24,
        0xFFF4F7FC, 0xFFFFC800
    )

    val WING_COLORS: List<Long> = listOf(
        0xFF181C24, 0xFFFF2D20, 0xFFFFC800, 0xFF00E5FF,
        0xFFF4F7FC, 0xFF2ECC71, 0xFFFF7A00, 0xFF7B2CBF
    )

    val DRIVER_NUMBERS: List<Int> = listOf(1, 4, 14, 16, 22, 33, 44, 55, 63, 77, 81, 99)
}

data class CarConfig(
    val carId: String,
    val bodyColor: Long,
    val accentColor: Long,
    val wingColor: Long,
    val rimColor: Long,
    val finishStyle: FinishStyle = FinishStyle.METALLIC,
    val trailStyle: TrailStyle = TrailStyle.CYAN_DRS,
    val driverNumber: Int = 1,
    val powerLevel: Int = 1,    // 1..5
    val aeroLevel: Int = 1,     // 1..5
    val ersLevel: Int = 1,      // 1..5
    val tireCompound: TireCompound = TireCompound.SOFT,
    val ownedTires: Set<TireCompound> = setOf(TireCompound.SOFT)
) {
    fun effectiveStats(blueprint: CarBlueprint): CarEffectiveStats {
        val topSpeed = (blueprint.baseTopSpeed + (powerLevel - 1) * 3.2f).coerceAtMost(112f)
        val accel = (blueprint.baseAcceleration + (powerLevel - 1) * 2.5f + (ersLevel - 1) * 1.2f).coerceAtMost(112f)
        val downforce = (blueprint.baseDownforce + (aeroLevel - 1) * 3.5f + tireCompound.dryGripBonus * 20f).coerceAtMost(112f)
        val ers = (blueprint.baseErsRecharge + (ersLevel - 1) * 4.0f).coerceAtMost(116f)
        return CarEffectiveStats(topSpeed, accel, downforce, ers)
    }

    companion object {
        fun defaultFor(blueprint: CarBlueprint): CarConfig = CarConfig(
            carId = blueprint.id,
            bodyColor = blueprint.defaultBodyColor,
            accentColor = blueprint.defaultAccentColor,
            wingColor = blueprint.defaultWingColor,
            rimColor = blueprint.defaultRimColor,
            driverNumber = blueprint.defaultNumber
        )
    }
}

data class CarEffectiveStats(
    val topSpeed: Float,
    val acceleration: Float,
    val downforce: Float,
    val ersRecharge: Float
)

data class LevelInfo(
    val levelNumber: Int,
    val name: String,
    val biome: Biome,
    val targetTimeMs: Long,
    val laps: Int,
    val complexity: Int,
    val unlocked: Boolean,
    val stars: Int = 0,
    val bestTimeMs: Long? = null,
    val bestLapMs: Long? = null
)

enum class ControlButtonId(
    val displayLabel: String,
    val defaultX: Float, // fraction of screen width [0..1]
    val defaultY: Float  // fraction of screen height [0..1]
) {
    STEER_LEFT("◀", 0.085f, 0.80f),
    STEER_RIGHT("▶", 0.215f, 0.80f),
    BRAKE("BRAKE", 0.725f, 0.82f),
    REVERSE("▼", 0.835f, 0.855f),
    GAS("▲", 0.925f, 0.76f),
    DRS_BOOST("DRS", 0.915f, 0.54f)
}

data class ControlButtonConfig(
    val id: ControlButtonId,
    val xFraction: Float = id.defaultX,
    val yFraction: Float = id.defaultY,
    val scale: Float = 1.0f,    // 0.70..1.50
    val opacity: Float = 0.82f  // 0.30..1.00
)

fun defaultControlLayout(): Map<ControlButtonId, ControlButtonConfig> =
    ControlButtonId.entries.associateWith { ControlButtonConfig(id = it) }

data class PlayerProfile(
    val userId: String,
    val displayName: String,
    val providerLabel: String = "GUEST",
    val coins: Int = 1200,
    val xp: Int = 0,
    val wins: Int = 0,
    val podiums: Int = 0,
    val racesCompleted: Int = 0,
    val highestUnlockedLevel: Int = 1,
    val selectedCarId: String = "rb20",
    val unlockedCarIds: Set<String> = setOf("rb20"),
    val bestLapOverallMs: Long? = null,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM,
    val soundEnabled: Boolean = true,
    val cameraMode: CameraMode = CameraMode.CHASE_FAR,
    val pendingSyncCount: Int = 0
) {
    val driverLevel: Int get() = max(1, (xp / 250) + 1)
    val levelProgressFraction: Float get() = (xp % 250) / 250f
}

data class MiniMapDot(
    val x: Float, // normalized 0..1
    val y: Float,
    val colorHex: Long,
    val isPlayer: Boolean
)

data class RaceHudState(
    val levelNumber: Int = 1,
    val biome: Biome = Biome.FOREST,
    val speedKmh: Int = 0,
    val gear: Int = 1,
    val rpmFraction: Float = 0f,
    val ersCharge: Float = 100f,
    val isDrsActive: Boolean = false,
    val isBraking: Boolean = false,
    val isReversing: Boolean = false,
    val lap: Int = 1,
    val totalLaps: Int = 2,
    val checkpointIndex: Int = 0,
    val totalCheckpoints: Int = 4,
    val position: Int = 1,
    val totalRacers: Int = 4,
    val raceTimeMs: Long = 0L,
    val currentLapMs: Long = 0L,
    val bestLapMs: Long? = null,
    val wrongWay: Boolean = false,
    val onIceZone: Boolean = false,
    val lightsOutStep: Int = 0, // 1..5 red lights, 0 = GO!
    val countdownActive: Boolean = true,
    val goBannerActive: Boolean = false,
    val finished: Boolean = false,
    val finishStars: Int = 0,
    val coinsEarned: Int = 0,
    val xpEarned: Int = 0,
    val paused: Boolean = false,
    val miniMapTrack: List<Pair<Float, Float>> = emptyList(),
    val miniMapDots: List<MiniMapDot> = emptyList()
)

data class FriendsLobbyMember(
    val userId: String,
    val name: String,
    val carId: String,
    val liveryColor: Long,
    val driverNumber: Int,
    val isHost: Boolean,
    val isPlayer: Boolean,
    val isReady: Boolean
)

data class FriendsRoomState(
    val roomCode: String = "",
    val isCreated: Boolean = false,
    val invitedFriendIds: List<String> = emptyList(),
    val members: List<FriendsLobbyMember> = emptyList(),
    val statusMessage: String = "Create or join a room to set up a custom grid."
)

fun formatRaceTime(ms: Long): String {
    val safe = ms.coerceAtLeast(0L)
    val minutes = (safe / 60000L)
    val seconds = (safe % 60000L) / 1000L
    val millis = (safe % 1000L) / 10L
    return "%d:%02d.%02d".format(minutes, seconds, millis)
}

fun upgradeCost(currentLevel: Int): Int = when (currentLevel) {
    1 -> 200
    2 -> 420
    3 -> 750
    4 -> 1200
    else -> 0
}

fun colorFromLong(argb: Long): Color = Color(argb)
