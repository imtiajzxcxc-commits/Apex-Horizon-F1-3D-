package com.example

import android.opengl.GLSurfaceView
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game3d.ApexRenderer
import com.example.game3d.SceneMode
import com.example.model.AppScreen
import com.example.model.CarCatalog
import com.example.model.CarConfig
import com.example.ui.components.PortraitGuardOverlay
import com.example.ui.components.SettingsDialog
import com.example.ui.components.SignInDialog
import com.example.ui.screens.ControlEditorScreen
import com.example.ui.screens.FriendsRoomScreen
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LevelsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RaceHudScreen
import com.example.ui.theme.ApexHorizonTheme
import com.example.ui.theme.DrsCyan
import com.example.ui.theme.PaddockSlate
import com.example.ui.theme.TextPrimary
import com.example.viewmodel.GameViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        applySystemBarMode(fullscreen = true)

        setContent {
            ApexHorizonTheme {
                val isFullscreen by viewModel.isFullscreen.collectAsStateWithLifecycle()
                LaunchedEffect(isFullscreen) {
                    applySystemBarMode(isFullscreen)
                }
                ApexHorizonRoot(viewModel = viewModel)
            }
        }
    }

    private fun applySystemBarMode(fullscreen: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (fullscreen) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}

@Composable
private fun ApexHorizonRoot(viewModel: GameViewModel) {
    val screen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val carConfigs by viewModel.carConfigs.collectAsStateWithLifecycle()
    val controlLayout by viewModel.controlLayout.collectAsStateWithLifecycle()
    val levels by viewModel.levelsList.collectAsStateWithLifecycle()
    val selectedBiomeFilter by viewModel.selectedBiomeFilter.collectAsStateWithLifecycle()
    val raceHud by viewModel.raceHud.collectAsStateWithLifecycle()
    val friendsRoom by viewModel.friendsRoom.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val isFullscreen by viewModel.isFullscreen.collectAsStateWithLifecycle()
    val showSettings by viewModel.showSettingsDialog.collectAsStateWithLifecycle()
    val showSignIn by viewModel.showSignInDialog.collectAsStateWithLifecycle()
    val toastMsg by viewModel.toastMessage.collectAsStateWithLifecycle()
    val raceTrigger by viewModel.raceTriggerCounter.collectAsStateWithLifecycle()
    val pendingRivals by viewModel.pendingLobbyRivals.collectAsStateWithLifecycle()

    val activeCarBp = CarCatalog.byId(profile.selectedCarId)
    val activeCarCfg = carConfigs[profile.selectedCarId] ?: CarConfig.defaultFor(activeCarBp)

    val rendererRef = remember { arrayOfNulls<ApexRenderer>(1) }
    val renderer = remember {
        ApexRenderer(
            input = viewModel.inputState,
            soundEngine = viewModel.soundEngine,
            onHudUpdate = { snapshot -> viewModel.onHudSnapshot(snapshot) },
            onRaceFinished = { pos, totalMs, bestLapMs ->
                val (stars, coins, xp) = viewModel.onRaceFinishedFromGl(pos, totalMs, bestLapMs)
                rendererRef[0]?.setRewardPreview(stars, coins, xp)
            }
        ).also { rendererRef[0] = it }
    }

    // Keep renderer synchronized with profile & screen state
    LaunchedEffect(activeCarCfg, activeCarBp) {
        renderer.setPlayerCar(activeCarCfg, activeCarBp)
    }
    LaunchedEffect(profile.graphicsQuality) {
        renderer.graphicsQuality = profile.graphicsQuality
    }
    LaunchedEffect(profile.cameraMode) {
        renderer.cameraMode = profile.cameraMode
    }
    LaunchedEffect(profile.soundEnabled) {
        viewModel.soundEngine.enabled = profile.soundEnabled
    }
    LaunchedEffect(screen) {
        renderer.sceneMode = when (screen) {
            AppScreen.HOME -> SceneMode.SHOWROOM
            AppScreen.GARAGE -> SceneMode.GARAGE
            AppScreen.RACE -> SceneMode.RACE
            else -> SceneMode.SHOWROOM
        }
    }
    LaunchedEffect(raceHud.paused) {
        renderer.paused = raceHud.paused
    }
    LaunchedEffect(raceTrigger) {
        if (raceTrigger > 0) {
            val info = viewModel.activeLevelInfo()
            renderer.requestStartRace(info.levelNumber, info.biome, info.laps, pendingRivals)
        }
    }
    LaunchedEffect(toastMsg) {
        if (toastMsg != null) {
            delay(2600L)
            viewModel.clearToast()
        }
    }

    // System back button navigation
    BackHandler(enabled = screen != AppScreen.HOME || showSettings || showSignIn) {
        when {
            showSettings -> viewModel.setShowSettings(false)
            showSignIn -> viewModel.setShowSignIn(false)
            else -> viewModel.navigateBack()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isPortrait = maxHeight > maxWidth
        if (isPortrait) {
            LaunchedEffect(Unit) {
                if (screen == AppScreen.RACE && !raceHud.paused) {
                    viewModel.togglePause()
                }
            }
        }

        // Persistent 60fps 3D OpenGL ES Surface across Showroom, Garage & Race
        var glViewRef = remember<GLSurfaceView?> { null }
        AndroidView(
            factory = { ctx ->
                GLSurfaceView(ctx).apply {
                    setEGLContextClientVersion(2)
                    setRenderer(renderer)
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                    preserveEGLContextOnPause = true
                    glViewRef = this
                }
            },
            modifier = Modifier.fillMaxSize()
        )
        DisposableEffect(Unit) {
            onDispose {
                glViewRef?.onPause()
                viewModel.soundEngine.activeInRace = false
            }
        }

        // Screen Router
        when (screen) {
            AppScreen.HOME -> HomeScreen(
                profile = profile,
                isOnline = isOnline,
                isFullscreen = isFullscreen,
                onPlayClick = { viewModel.navigateTo(AppScreen.GARAGE) },
                onFriendsClick = { viewModel.navigateTo(AppScreen.FRIENDS_ROOM) },
                onProfileClick = { viewModel.navigateTo(AppScreen.PROFILE) },
                onSettingsClick = { viewModel.setShowSettings(true) },
                onSignInClick = { viewModel.setShowSignIn(true) },
                onFullscreenToggle = { viewModel.toggleFullscreen() }
            )
            AppScreen.GARAGE -> GarageScreen(
                profile = profile,
                activeConfig = activeCarCfg,
                inputState = viewModel.inputState,
                onBack = { viewModel.navigateBack() },
                onContinueToLevels = { viewModel.navigateTo(AppScreen.LEVELS) },
                onSelectOrUnlockCar = { viewModel.selectOrUnlockCar(it) },
                onCustomize = { viewModel.updateCarCustomization(it) },
                onCycleFinish = { viewModel.cycleFinishStyle() },
                onSelectTrail = { viewModel.selectTrailStyle(it) },
                onUpgradeStat = { viewModel.upgradeCarStat(it) },
                onSelectOrBuyTire = { viewModel.selectOrBuyTire(it) }
            )
            AppScreen.LEVELS -> LevelsScreen(
                levels = levels,
                highestUnlockedLevel = profile.highestUnlockedLevel,
                selectedFilter = selectedBiomeFilter,
                onFilterSelected = { viewModel.setBiomeFilter(it) },
                onSelectLevel = { levelNum -> viewModel.startRace(levelNum) },
                onLoadMore = { viewModel.loadMoreLevels() },
                onBack = { viewModel.navigateBack() }
            )
            AppScreen.RACE -> RaceHudScreen(
                hud = raceHud,
                controlLayout = controlLayout,
                cameraMode = profile.cameraMode,
                graphicsQuality = profile.graphicsQuality,
                soundEnabled = profile.soundEnabled,
                isOnline = isOnline,
                isFullscreen = isFullscreen,
                inputState = viewModel.inputState,
                onToggleCamera = { viewModel.cycleCameraMode() },
                onToggleGraphics = { viewModel.cycleGraphicsQuality() },
                onToggleSound = { viewModel.toggleSound() },
                onToggleFullscreen = { viewModel.toggleFullscreen() },
                onPause = { viewModel.togglePause() },
                onResume = { viewModel.resumeRace() },
                onRestart = { viewModel.replayRace() },
                onCustomizeControls = { viewModel.navigateTo(AppScreen.CONTROL_EDITOR) },
                onNextLevel = { viewModel.nextLevelRace() },
                onGarage = { viewModel.navigateTo(AppScreen.GARAGE) },
                onHome = { viewModel.navigateTo(AppScreen.HOME) }
            )
            AppScreen.CONTROL_EDITOR -> ControlEditorScreen(
                initialLayout = controlLayout,
                onSave = { viewModel.saveControlLayout(it) },
                onResetDefault = { viewModel.resetControlLayout() },
                onBack = { viewModel.navigateBack() }
            )
            AppScreen.PROFILE -> ProfileScreen(
                profile = profile,
                onBack = { viewModel.navigateBack() },
                onUpdateName = { viewModel.updateDisplayName(it) },
                onCopiedToast = { viewModel.showToast(it) },
                onOpenSignIn = { viewModel.setShowSignIn(true) }
            )
            AppScreen.FRIENDS_ROOM -> FriendsRoomScreen(
                profile = profile,
                roomState = friendsRoom,
                onCreateRoom = { viewModel.createPrivateRoom() },
                onJoinRoom = { viewModel.joinRoomByCode(it) },
                onInviteFriend = { viewModel.inviteFriendById(it) },
                onStartRace = { viewModel.startLobbyRace() },
                onBack = { viewModel.navigateBack() }
            )
        }

        // Modals
        if (showSettings) {
            SettingsDialog(
                profile = profile,
                onCycleGraphics = { viewModel.cycleGraphicsQuality() },
                onCycleCamera = { viewModel.cycleCameraMode() },
                onToggleSound = { viewModel.toggleSound() },
                onCustomizeControls = { viewModel.navigateTo(AppScreen.CONTROL_EDITOR) },
                onOpenSignIn = { viewModel.setShowSignIn(true) },
                onDismiss = { viewModel.setShowSettings(false) }
            )
        }
        if (showSignIn) {
            SignInDialog(
                profile = profile,
                onCloudNoticeToast = { viewModel.showToast(it) },
                onResetGuest = { viewModel.resetGuestProfile() },
                onDismiss = { viewModel.setShowSignIn(false) }
            )
        }

        // Toast pill
        AnimatedVisibility(
            visible = toastMsg != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 18.dp)
        ) {
            Surface(
                color = PaddockSlate.copy(alpha = 0.95f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, DrsCyan)
            ) {
                Text(
                    text = toastMsg ?: "",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        // Strict Landscape Orientation Guard
        if (isPortrait) {
            PortraitGuardOverlay()
        }
    }
}
