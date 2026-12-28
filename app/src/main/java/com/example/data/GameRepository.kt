package com.example.data

import com.example.model.Biome
import com.example.model.CameraMode
import com.example.model.CarBlueprint
import com.example.model.CarCatalog
import com.example.model.CarConfig
import com.example.model.ControlButtonConfig
import com.example.model.ControlButtonId
import com.example.model.FinishStyle
import com.example.model.GraphicsQuality
import com.example.model.LevelInfo
import com.example.model.PlayerProfile
import com.example.model.TireCompound
import com.example.model.TrailStyle
import com.example.model.defaultControlLayout
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlin.math.min
import kotlin.random.Random

class GameRepository(private val dao: ApexDao) {

    val profileFlow: Flow<PlayerProfile> = combine(
        dao.observeProfile(),
        dao.observePendingSyncCount()
    ) { entity, pendingCount ->
        val p = entity?.toDomain() ?: createDefaultProfile()
        p.copy(pendingSyncCount = pendingCount)
    }

    val carConfigsFlow: Flow<Map<String, CarConfig>> = dao.observeCarConfigs().map { list ->
        val base = CarCatalog.ALL.associate { it.id to CarConfig.defaultFor(it) }.toMutableMap()
        list.forEach { entity ->
            base[entity.carId] = entity.toDomain()
        }
        base
    }

    val levelRecordsFlow: Flow<Map<Int, LevelRecordEntity>> = dao.observeLevelRecords().map { list ->
        list.associateBy { it.levelNumber }
    }

    val controlLayoutFlow: Flow<Map<ControlButtonId, ControlButtonConfig>> = dao.observeControlLayouts().map { list ->
        val base = defaultControlLayout().toMutableMap()
        list.forEach { entity ->
            val id = ControlButtonId.entries.firstOrNull { it.name == entity.buttonId } ?: return@forEach
            base[id] = ControlButtonConfig(
                id = id,
                xFraction = entity.xFraction.coerceIn(0.05f, 0.95f),
                yFraction = entity.yFraction.coerceIn(0.18f, 0.92f),
                scale = entity.scale.coerceIn(0.70f, 1.50f),
                opacity = entity.opacity.coerceIn(0.30f, 1.00f)
            )
        }
        base
    }

    suspend fun ensureInitialized() {
        if (dao.getProfileOnce() == null) {
            val defaultProfile = createDefaultProfile()
            dao.upsertProfile(defaultProfile.toEntity())
            CarCatalog.ALL.forEach { bp ->
                dao.upsertCarConfig(CarConfig.defaultFor(bp).toEntity())
            }
        }
    }

    suspend fun saveProfile(profile: PlayerProfile, syncEventType: String? = null) {
        dao.upsertProfile(profile.toEntity())
        if (syncEventType != null) {
            dao.enqueueSyncEvent(
                SyncQueueEntity(
                    eventType = syncEventType,
                    payloadJson = """{"userId":"${profile.userId}","xp":${profile.xp},"coins":${profile.coins},"wins":${profile.wins}}""",
                    createdAtMs = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun saveCarConfig(config: CarConfig) {
        dao.upsertCarConfig(config.toEntity())
        dao.enqueueSyncEvent(
            SyncQueueEntity(
                eventType = "CAR_CUSTOMIZATION",
                payloadJson = """{"carId":"${config.carId}","power":${config.powerLevel},"aero":${config.aeroLevel},"ers":${config.ersLevel}}""",
                createdAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveControlLayout(layout: Map<ControlButtonId, ControlButtonConfig>) {
        val entities = layout.values.map {
            ControlLayoutEntity(
                buttonId = it.id.name,
                xFraction = it.xFraction,
                yFraction = it.yFraction,
                scale = it.scale,
                opacity = it.opacity
            )
        }
        dao.upsertControlLayouts(entities)
        dao.enqueueSyncEvent(
            SyncQueueEntity(
                eventType = "CONTROL_LAYOUT",
                payloadJson = """{"buttons":${entities.size}}""",
                createdAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun resetControlLayout() {
        dao.clearControlLayouts()
    }

    suspend fun recordRaceFinish(
        levelNumber: Int,
        finishPosition: Int,
        totalTimeMs: Long,
        bestLapMs: Long,
        stars: Int,
        coinsEarned: Int,
        xpEarned: Int
    ) {
        val current = dao.getProfileOnce()?.toDomain() ?: createDefaultProfile()
        val prevLevel = dao.getLevelRecord(levelNumber)

        val mergedStars = maxOf(prevLevel?.stars ?: 0, stars)
        val mergedBestTime = if (prevLevel == null) totalTimeMs else min(prevLevel.bestTimeMs, totalTimeMs)
        val mergedBestLap = if (prevLevel == null) bestLapMs else min(prevLevel.bestLapMs, bestLapMs)

        dao.upsertLevelRecord(
            LevelRecordEntity(
                levelNumber = levelNumber,
                stars = mergedStars,
                bestTimeMs = mergedBestTime,
                bestLapMs = mergedBestLap,
                completedCount = (prevLevel?.completedCount ?: 0) + 1
            )
        )

        val nextUnlocked = maxOf(current.highestUnlockedLevel, levelNumber + 1)
        val overallBestLap = if (current.bestLapOverallMs == null) bestLapMs else min(current.bestLapOverallMs, bestLapMs)
        val updated = current.copy(
            coins = current.coins + coinsEarned,
            xp = current.xp + xpEarned,
            wins = current.wins + if (finishPosition == 1) 1 else 0,
            podiums = current.podiums + if (finishPosition <= 3) 1 else 0,
            racesCompleted = current.racesCompleted + 1,
            highestUnlockedLevel = nextUnlocked,
            bestLapOverallMs = overallBestLap
        )
        dao.upsertProfile(updated.toEntity())
        dao.enqueueSyncEvent(
            SyncQueueEntity(
                eventType = "RACE_FINISH",
                payloadJson = """{"level":$levelNumber,"pos":$finishPosition,"stars":$mergedStars,"timeMs":$mergedBestTime}""",
                createdAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun resetGuestProfile() {
        dao.clearLevelRecords()
        dao.clearCarConfigs()
        dao.clearControlLayouts()
        dao.clearSyncQueue()
        val fresh = createDefaultProfile()
        dao.upsertProfile(fresh.toEntity())
        CarCatalog.ALL.forEach { bp ->
            dao.upsertCarConfig(CarConfig.defaultFor(bp).toEntity())
        }
    }

    private fun createDefaultProfile(): PlayerProfile {
        val code = Random.nextInt(1000, 9999)
        return PlayerProfile(
            userId = "AHF1-$code",
            displayName = "Apex Rookie",
            providerLabel = "GUEST",
            coins = 1200,
            xp = 0,
            highestUnlockedLevel = 1,
            selectedCarId = "rb20",
            unlockedCarIds = setOf("rb20")
        )
    }

    companion object {
        private val FOREST_NAMES = listOf("Emerald Chicane", "Silverleaf Pines", "Timber Ridge", "Canopy Hairpin", "Oakwood Apex")
        private val DESERT_NAMES = listOf("Dune Mirage", "Red Mesa", "Sunset Oasis", "Canyon Switchback", "Scorpion Night")
        private val SNOW_NAMES = listOf("Glacier Peak", "Frostbite Run", "Alpine Summit", "Icefall Hairpin", "Polar Horizon")

        fun buildLevelInfo(
            levelNumber: Int,
            highestUnlockedLevel: Int,
            record: LevelRecordEntity?
        ): LevelInfo {
            val biome = when ((levelNumber - 1) % 3) {
                0 -> Biome.FOREST
                1 -> Biome.DESERT
                else -> Biome.SNOW
            }
            val namePool = when (biome) {
                Biome.FOREST -> FOREST_NAMES
                Biome.DESERT -> DESERT_NAMES
                Biome.SNOW -> SNOW_NAMES
            }
            val baseName = namePool[((levelNumber - 1) / 3) % namePool.size]
            val tier = ((levelNumber - 1) / 15) + 1
            val name = if (tier > 1) "$baseName II".replace("II", Roman(tier)) else baseName
            val laps = if (levelNumber <= 2) 2 else if (levelNumber % 5 == 0) 3 else 2
            val complexity = 1 + ((levelNumber - 1) % 8)
            val targetTimeMs = (laps * (26_000L + complexity * 1_650L)).coerceAtMost(130_000L)
            return LevelInfo(
                levelNumber = levelNumber,
                name = name,
                biome = biome,
                targetTimeMs = targetTimeMs,
                laps = laps,
                complexity = complexity,
                unlocked = levelNumber <= highestUnlockedLevel,
                stars = record?.stars ?: 0,
                bestTimeMs = record?.bestTimeMs,
                bestLapMs = record?.bestLapMs
            )
        }

        private fun Roman(n: Int): String = when (n) {
            2 -> "II"
            3 -> "III"
            4 -> "IV"
            5 -> "V"
            else -> "X$n"
        }
    }
}

private fun PlayerProfileEntity.toDomain(): PlayerProfile = PlayerProfile(
    userId = userId,
    displayName = displayName,
    providerLabel = providerLabel,
    coins = coins,
    xp = xp,
    wins = wins,
    podiums = podiums,
    racesCompleted = racesCompleted,
    highestUnlockedLevel = highestUnlockedLevel,
    selectedCarId = selectedCarId,
    unlockedCarIds = unlockedCarIdsCsv.split(",").filter { it.isNotBlank() }.toSet().ifEmpty { setOf("rb20") },
    bestLapOverallMs = bestLapOverallMs,
    graphicsQuality = GraphicsQuality.entries.firstOrNull { it.name == graphicsQuality } ?: GraphicsQuality.MEDIUM,
    soundEnabled = soundEnabled,
    cameraMode = CameraMode.entries.firstOrNull { it.name == cameraMode } ?: CameraMode.CHASE_FAR
)

private fun PlayerProfile.toEntity(): PlayerProfileEntity = PlayerProfileEntity(
    id = 1,
    userId = userId,
    displayName = displayName,
    providerLabel = providerLabel,
    coins = coins,
    xp = xp,
    wins = wins,
    podiums = podiums,
    racesCompleted = racesCompleted,
    highestUnlockedLevel = highestUnlockedLevel,
    selectedCarId = selectedCarId,
    unlockedCarIdsCsv = unlockedCarIds.joinToString(","),
    bestLapOverallMs = bestLapOverallMs,
    graphicsQuality = graphicsQuality.name,
    soundEnabled = soundEnabled,
    cameraMode = cameraMode.name
)

private fun CarConfigEntity.toDomain(): CarConfig = CarConfig(
    carId = carId,
    bodyColor = bodyColor,
    accentColor = accentColor,
    wingColor = wingColor,
    rimColor = rimColor,
    finishStyle = FinishStyle.entries.firstOrNull { it.name == finishStyle } ?: FinishStyle.METALLIC,
    trailStyle = TrailStyle.entries.firstOrNull { it.name == trailStyle } ?: TrailStyle.CYAN_DRS,
    driverNumber = driverNumber,
    powerLevel = powerLevel.coerceIn(1, 5),
    aeroLevel = aeroLevel.coerceIn(1, 5),
    ersLevel = ersLevel.coerceIn(1, 5),
    tireCompound = TireCompound.entries.firstOrNull { it.name == tireCompound } ?: TireCompound.SOFT,
    ownedTires = ownedTiresCsv.split(",").mapNotNull { token ->
        TireCompound.entries.firstOrNull { it.name == token }
    }.toSet().ifEmpty { setOf(TireCompound.SOFT) }
)

private fun CarConfig.toEntity(): CarConfigEntity = CarConfigEntity(
    carId = carId,
    bodyColor = bodyColor,
    accentColor = accentColor,
    wingColor = wingColor,
    rimColor = rimColor,
    finishStyle = finishStyle.name,
    trailStyle = trailStyle.name,
    driverNumber = driverNumber,
    powerLevel = powerLevel,
    aeroLevel = aeroLevel,
    ersLevel = ersLevel,
    tireCompound = tireCompound.name,
    ownedTiresCsv = ownedTires.joinToString(",") { it.name }
)
