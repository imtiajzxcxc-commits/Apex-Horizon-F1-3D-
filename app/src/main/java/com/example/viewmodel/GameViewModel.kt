package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ApexDatabase
import com.example.data.GameRepository
import com.example.data.LevelRecordEntity
import com.example.game3d.F1SoundEngine
import com.example.game3d.RaceInputState
import com.example.model.AppScreen
import com.example.model.Biome
import com.example.model.CameraMode
import com.example.model.CarCatalog
import com.example.model.CarConfig
import com.example.model.ControlButtonConfig
import com.example.model.ControlButtonId
import com.example.model.FinishStyle
import com.example.model.FriendsLobbyMember
import com.example.model.FriendsRoomState
import com.example.model.GraphicsQuality
import com.example.model.LevelInfo
import com.example.model.PlayerProfile
import com.example.model.RaceHudState
import com.example.model.TireCompound
import com.example.model.TrailStyle
import com.example.model.defaultControlLayout
import com.example.model.upgradeCost
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GameRepository(ApexDatabase.getInstance(application).dao())

    val inputState = RaceInputState()
    val soundEngine = F1SoundEngine()

    private val _currentScreen = MutableStateFlow(AppScreen.HOME)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private var screenBeforeEditor: AppScreen = AppScreen.HOME

    private val _isOnline = MutableStateFlow(checkCurrentConnectivity(application))
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _isFullscreen = MutableStateFlow(true)
    val isFullscreen: StateFlow<Boolean> = _isFullscreen.asStateFlow()

    private val _showSettingsDialog = MutableStateFlow(false)
    val showSettingsDialog: StateFlow<Boolean> = _showSettingsDialog.asStateFlow()

    private val _showSignInDialog = MutableStateFlow(false)
    val showSignInDialog: StateFlow<Boolean> = _showSignInDialog.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _selectedBiomeFilter = MutableStateFlow<Biome?>(null)
    val selectedBiomeFilter: StateFlow<Biome?> = _selectedBiomeFilter.asStateFlow()

    private val _loadedLevelCount = MutableStateFlow(15)
    val loadedLevelCount: StateFlow<Int> = _loadedLevelCount.asStateFlow()

    private val _activeLevelNumber = MutableStateFlow(1)
    val activeLevelNumber: StateFlow<Int> = _activeLevelNumber.asStateFlow()

    private val _raceTriggerCounter = MutableStateFlow(0)
    val raceTriggerCounter: StateFlow<Int> = _raceTriggerCounter.asStateFlow()

    private val _pendingLobbyRivals = MutableStateFlow<List<CarConfig>>(emptyList())
    val pendingLobbyRivals: StateFlow<List<CarConfig>> = _pendingLobbyRivals.asStateFlow()

    private val _raceHud = MutableStateFlow(RaceHudState())
    val raceHud: StateFlow<RaceHudState> = _raceHud.asStateFlow()

    private val _friendsRoom = MutableStateFlow(FriendsRoomState())
    val friendsRoom: StateFlow<FriendsRoomState> = _friendsRoom.asStateFlow()

    val profile: StateFlow<PlayerProfile> = repository.profileFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        PlayerProfile(userId = "AHF1-0001", displayName = "Apex Rookie")
    )

    val carConfigs: StateFlow<Map<String, CarConfig>> = repository.carConfigsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        CarCatalog.ALL.associate { it.id to CarConfig.defaultFor(it) }
    )

    val levelRecords: StateFlow<Map<Int, LevelRecordEntity>> = repository.levelRecordsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyMap()
    )

    val controlLayout: StateFlow<Map<ControlButtonId, ControlButtonConfig>> = repository.controlLayoutFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        defaultControlLayout()
    )

    val levelsList: StateFlow<List<LevelInfo>> = combine(
        profile,
        levelRecords,
        _loadedLevelCount,
        _selectedBiomeFilter
    ) { p, records, count, filter ->
        (1..count).map { num ->
            GameRepository.buildLevelInfo(num, p.highestUnlockedLevel, records[num])
        }.filter { filter == null || it.biome == filter }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var connectivityManager: ConnectivityManager? = null
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _isOnline.value = true
        }
        override fun onLost(network: Network) {
            _isOnline.value = false
        }
    }

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
        }
        soundEngine.start()
        registerNetworkCallback(application)
    }

    private fun registerNetworkCallback(context: Context) {
        try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            connectivityManager = cm
            val req = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(req, networkCallback)
        } catch (_: Exception) {
            // Leave initial value
        }
    }

    private fun checkCurrentConnectivity(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            false
        }
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.stop()
        try {
            connectivityManager?.unregisterNetworkCallback(networkCallback)
        } catch (_: Exception) {
        }
    }

    fun navigateTo(screen: AppScreen) {
        if (screen == AppScreen.CONTROL_EDITOR) {
            screenBeforeEditor = _currentScreen.value
        }
        inputState.clearRaceInputs()
        _currentScreen.value = screen
    }

    fun navigateBack() {
        when (_currentScreen.value) {
            AppScreen.HOME -> Unit
            AppScreen.GARAGE -> _currentScreen.value = AppScreen.HOME
            AppScreen.LEVELS -> _currentScreen.value = AppScreen.GARAGE
            AppScreen.PROFILE -> _currentScreen.value = AppScreen.HOME
            AppScreen.FRIENDS_ROOM -> _currentScreen.value = AppScreen.HOME
            AppScreen.CONTROL_EDITOR -> _currentScreen.value = screenBeforeEditor
            AppScreen.RACE -> {
                togglePause()
            }
        }
    }

    fun toggleFullscreen() {
        _isFullscreen.value = !_isFullscreen.value
    }

    fun setShowSettings(show: Boolean) {
        _showSettingsDialog.value = show
    }

    fun setShowSignIn(show: Boolean) {
        _showSignInDialog.value = show
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun setBiomeFilter(biome: Biome?) {
        _selectedBiomeFilter.value = biome
    }

    fun loadMoreLevels() {
        _loadedLevelCount.value += 15
    }

    fun activeLevelInfo(): LevelInfo =
        GameRepository.buildLevelInfo(_activeLevelNumber.value, profile.value.highestUnlockedLevel, levelRecords.value[_activeLevelNumber.value])

    fun currentCarConfig(): CarConfig {
        val id = profile.value.selectedCarId
        return carConfigs.value[id] ?: CarConfig.defaultFor(CarCatalog.byId(id))
    }

    fun startRace(levelNumber: Int, lobbyRivals: List<CarConfig> = emptyList()) {
        val info = GameRepository.buildLevelInfo(levelNumber, profile.value.highestUnlockedLevel, levelRecords.value[levelNumber])
        _activeLevelNumber.value = levelNumber
        _pendingLobbyRivals.value = lobbyRivals
        _raceHud.value = RaceHudState(
            levelNumber = levelNumber,
            biome = info.biome,
            totalLaps = info.laps,
            countdownActive = true,
            lightsOutStep = 1
        )
        inputState.clearRaceInputs()
        _raceTriggerCounter.value += 1
        _currentScreen.value = AppScreen.RACE
    }

    fun replayRace() = startRace(_activeLevelNumber.value, _pendingLobbyRivals.value)

    fun nextLevelRace() = startRace(_activeLevelNumber.value + 1, emptyList())

    fun togglePause() {
        val next = !_raceHud.value.paused
        _raceHud.value = _raceHud.value.copy(paused = next)
        inputState.clearRaceInputs()
    }

    fun resumeRace() {
        _raceHud.value = _raceHud.value.copy(paused = false)
    }

    fun onHudSnapshot(state: RaceHudState) {
        val cur = _raceHud.value
        _raceHud.value = state.copy(
            paused = cur.paused,
            finishStars = if (state.finished) cur.finishStars.coerceAtLeast(state.finishStars) else 0,
            coinsEarned = if (state.finished) cur.coinsEarned.coerceAtLeast(state.coinsEarned) else 0,
            xpEarned = if (state.finished) cur.xpEarned.coerceAtLeast(state.xpEarned) else 0
        )
    }

    fun onRaceFinishedFromGl(finishPos: Int, totalTimeMs: Long, bestLapMs: Long): Triple<Int, Int, Int> {
        val level = _activeLevelNumber.value
        val stars = when (finishPos) {
            1 -> 3
            2 -> 2
            3 -> 1
            else -> 1
        }
        val coins = when (finishPos) {
            1 -> 320 + level * 20
            2 -> 210 + level * 14
            3 -> 140 + level * 10
            else -> 80 + level * 6
        }
        val xp = when (finishPos) {
            1 -> 150 + level * 10
            2 -> 105 + level * 8
            3 -> 75 + level * 6
            else -> 45 + level * 4
        }
        _raceHud.value = _raceHud.value.copy(
            finished = true,
            position = finishPos,
            raceTimeMs = totalTimeMs,
            bestLapMs = bestLapMs,
            finishStars = stars,
            coinsEarned = coins,
            xpEarned = xp
        )
        viewModelScope.launch {
            repository.recordRaceFinish(level, finishPos, totalTimeMs, bestLapMs, stars, coins, xp)
        }
        return Triple(stars, coins, xp)
    }

    fun selectOrUnlockCar(carId: String) {
        val p = profile.value
        val bp = CarCatalog.byId(carId)
        if (carId in p.unlockedCarIds) {
            viewModelScope.launch {
                repository.saveProfile(p.copy(selectedCarId = carId), "PROFILE_UPDATE")
            }
        } else {
            if (p.coins >= bp.unlockCoins) {
                viewModelScope.launch {
                    repository.saveProfile(
                        p.copy(
                            coins = p.coins - bp.unlockCoins,
                            unlockedCarIds = p.unlockedCarIds + carId,
                            selectedCarId = carId
                        ),
                        "CAR_UNLOCK"
                    )
                    showToast("${bp.code} unlocked!")
                }
            } else {
                showToast("Need ${bp.unlockCoins} coins to unlock ${bp.code}")
            }
        }
    }

    fun updateCarCustomization(transform: (CarConfig) -> CarConfig) {
        val cfg = transform(currentCarConfig())
        viewModelScope.launch {
            repository.saveCarConfig(cfg)
        }
    }

    fun cycleFinishStyle() {
        updateCarCustomization { cfg ->
            val next = if (cfg.finishStyle == FinishStyle.METALLIC) FinishStyle.MATTE else FinishStyle.METALLIC
            cfg.copy(finishStyle = next)
        }
    }

    fun selectTrailStyle(trail: TrailStyle) {
        updateCarCustomization { it.copy(trailStyle = trail) }
    }

    fun upgradeCarStat(stat: String) {
        val p = profile.value
        val cfg = currentCarConfig()
        val curLvl = when (stat) {
            "power" -> cfg.powerLevel
            "aero" -> cfg.aeroLevel
            else -> cfg.ersLevel
        }
        if (curLvl >= 5) {
            showToast("Already at MAX level 5")
            return
        }
        val cost = upgradeCost(curLvl)
        if (p.coins < cost) {
            showToast("Need $cost coins to upgrade")
            return
        }
        val updatedCfg = when (stat) {
            "power" -> cfg.copy(powerLevel = curLvl + 1)
            "aero" -> cfg.copy(aeroLevel = curLvl + 1)
            else -> cfg.copy(ersLevel = curLvl + 1)
        }
        viewModelScope.launch {
            repository.saveProfile(p.copy(coins = p.coins - cost), "UPGRADE")
            repository.saveCarConfig(updatedCfg)
            showToast("${stat.uppercase()} upgraded to Lv.${curLvl + 1}")
        }
    }

    fun selectOrBuyTire(tire: TireCompound) {
        val p = profile.value
        val cfg = currentCarConfig()
        if (tire in cfg.ownedTires) {
            viewModelScope.launch { repository.saveCarConfig(cfg.copy(tireCompound = tire)) }
        } else if (p.coins >= tire.costCoins) {
            viewModelScope.launch {
                repository.saveProfile(p.copy(coins = p.coins - tire.costCoins), "TIRE_BUY")
                repository.saveCarConfig(cfg.copy(tireCompound = tire, ownedTires = cfg.ownedTires + tire))
                showToast("${tire.label} equipped!")
            }
        } else {
            showToast("Need ${tire.costCoins} coins for ${tire.label}")
        }
    }

    fun cycleGraphicsQuality() {
        val p = profile.value
        val next = when (p.graphicsQuality) {
            GraphicsQuality.LOW -> GraphicsQuality.MEDIUM
            GraphicsQuality.MEDIUM -> GraphicsQuality.HIGH
            GraphicsQuality.HIGH -> GraphicsQuality.LOW
        }
        viewModelScope.launch {
            repository.saveProfile(p.copy(graphicsQuality = next))
        }
    }

    fun cycleCameraMode() {
        val p = profile.value
        val all = CameraMode.entries
        val next = all[(all.indexOf(p.cameraMode) + 1) % all.size]
        viewModelScope.launch {
            repository.saveProfile(p.copy(cameraMode = next))
        }
    }

    fun toggleSound() {
        val p = profile.value
        val next = !p.soundEnabled
        soundEngine.enabled = next
        viewModelScope.launch {
            repository.saveProfile(p.copy(soundEnabled = next))
        }
    }

    fun updateDisplayName(name: String) {
        val trimmed = name.trim().take(18)
        if (trimmed.isEmpty()) return
        val p = profile.value
        viewModelScope.launch {
            repository.saveProfile(p.copy(displayName = trimmed), "PROFILE_UPDATE")
            showToast("Driver name updated")
        }
    }

    fun saveControlLayout(layout: Map<ControlButtonId, ControlButtonConfig>) {
        viewModelScope.launch {
            repository.saveControlLayout(layout)
            showToast("Controls saved")
            navigateBack()
        }
    }

    fun resetControlLayout() {
        viewModelScope.launch {
            repository.resetControlLayout()
            showToast("Controls reset to default")
        }
    }

    fun resetGuestProfile() {
        viewModelScope.launch {
            repository.resetGuestProfile()
            showToast("Fresh guest profile created")
        }
    }

    // Friends Room (Offline-first local rival grid lobby)
    fun createPrivateRoom() {
        val code = "AHF-${Random.nextInt(100, 999)}"
        val p = profile.value
        val myCfg = currentCarConfig()
        val rivals = CarCatalog.ALL.filter { it.id != p.selectedCarId }.take(3).mapIndexed { idx, bp ->
            FriendsLobbyMember(
                userId = "AHF1-${Random.nextInt(1000, 9999)}",
                name = listOf("Vortex AI", "Apex Ghost", "Nitro Bot")[idx],
                carId = bp.id,
                liveryColor = bp.defaultBodyColor,
                driverNumber = bp.defaultNumber,
                isHost = false,
                isPlayer = false,
                isReady = true
            )
        }
        _friendsRoom.value = FriendsRoomState(
            roomCode = code,
            isCreated = true,
            members = listOf(
                FriendsLobbyMember(
                    userId = p.userId,
                    name = p.displayName,
                    carId = p.selectedCarId,
                    liveryColor = myCfg.bodyColor,
                    driverNumber = myCfg.driverNumber,
                    isHost = true,
                    isPlayer = true,
                    isReady = true
                )
            ) + rivals,
            statusMessage = "Room $code ready • Offline local rival grid"
        )
    }

    fun joinRoomByCode(code: String) {
        val cleaned = code.trim().uppercase()
        if (cleaned.length < 4) {
            showToast("Enter a valid Room Code")
            return
        }
        createPrivateRoom()
        _friendsRoom.value = _friendsRoom.value.copy(
            roomCode = cleaned,
            statusMessage = "Joined $cleaned (Offline mode: racing local AI ghosts)"
        )
    }

    fun inviteFriendById(friendId: String) {
        val cleaned = friendId.trim().uppercase()
        if (cleaned.length < 4) {
            showToast("Enter a valid User ID (e.g. AHF1-8492)")
            return
        }
        val cur = _friendsRoom.value
        if (!cur.isCreated) createPrivateRoom()
        val updated = _friendsRoom.value
        val newMember = FriendsLobbyMember(
            userId = cleaned,
            name = "Driver ${cleaned.takeLast(4)}",
            carId = CarCatalog.ALL[updated.invitedFriendIds.size % CarCatalog.ALL.size].id,
            liveryColor = CarCatalog.LIVERY_COLORS[(updated.invitedFriendIds.size * 2) % CarCatalog.LIVERY_COLORS.size],
            driverNumber = CarCatalog.DRIVER_NUMBERS[(updated.invitedFriendIds.size + 3) % CarCatalog.DRIVER_NUMBERS.size],
            isHost = false,
            isPlayer = false,
            isReady = true
        )
        _friendsRoom.value = updated.copy(
            invitedFriendIds = (updated.invitedFriendIds + cleaned).distinct(),
            members = (updated.members.take(1) + newMember + updated.members.drop(1)).take(4),
            statusMessage = "Added $cleaned to local grid queue"
        )
        showToast("Invite queued for $cleaned")
    }

    fun startLobbyRace() {
        val rivalConfigs = _friendsRoom.value.members
            .filter { !it.isPlayer }
            .take(3)
            .map { member ->
                val bp = CarCatalog.byId(member.carId)
                CarConfig.defaultFor(bp).copy(
                    bodyColor = member.liveryColor,
                    driverNumber = member.driverNumber
                )
            }
        startRace(profile.value.highestUnlockedLevel.coerceAtLeast(1), rivalConfigs)
    }
}
