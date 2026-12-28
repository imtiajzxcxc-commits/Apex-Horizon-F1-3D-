package com.example.game3d

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.model.Biome
import com.example.model.CameraMode
import com.example.model.CarBlueprint
import com.example.model.CarCatalog
import com.example.model.CarConfig
import com.example.model.GraphicsQuality
import com.example.model.MiniMapDot
import com.example.model.RaceHudState
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class SceneMode {
    SHOWROOM,
    GARAGE,
    RACE
}

private class CarActor(
    val isPlayer: Boolean,
    var config: CarConfig,
    val blueprint: CarBlueprint,
    var aiLaneOffset: Float = 0f,
    var baseLaneOffset: Float = 0f,
    var aiPaceFactor: Float = 1f
) {
    val body = CarCollisionPhysics.BodyState(isPlayer = isPlayer, x = 0f, z = 0f, headingRad = 0f)
    var x: Float
        get() = body.x
        set(value) { body.x = value }
    var y = 0f
    var z: Float
        get() = body.z
        set(value) { body.z = value }
    var headingRad: Float
        get() = body.headingRad
        set(value) { body.headingRad = value }
    var speed: Float
        get() = body.speedAlongHeading
        set(value) {
            body.vx = sin(body.headingRad) * value
            body.vz = cos(body.headingRad) * value
        }
    var steerVisual = 0f   // deg
    var wheelSpin = 0f     // deg
    var drsOpen = 0f       // 0..1
    var isBraking = false
    var trackIdx = 0
    var nextCheckpoint = 0 // 0=CP1, 1=CP2, 2=CP3, 3=Finish
    var lap = 1
    var totalProgress = 0f
    var wrongWay = false
    var onIce = false
    var finished = false
    var finishTimeMs = 0L
    var lapStartMs = 0L
    var bestLapMs: Long? = null
}

private class SkidMark {
    var active = false
    var x = 0f; var y = 0f; var z = 0f
    var headingDeg = 0f
    var alpha = 0f
}

private class Particle3D {
    var active = false
    var x = 0f; var y = 0f; var z = 0f
    var vx = 0f; var vy = 0f; var vz = 0f
    var life = 0f; var maxLife = 1f
    var size = 0.2f
    var colorArgb = 0xFFFFFFFFL
}

class ApexRenderer(
    private val input: RaceInputState,
    private val soundEngine: F1SoundEngine,
    private val onHudUpdate: (RaceHudState) -> Unit,
    private val onRaceFinished: (finishPos: Int, totalTimeMs: Long, bestLapMs: Long) -> Unit
) : GLSurfaceView.Renderer {

    @Volatile var sceneMode: SceneMode = SceneMode.SHOWROOM
    @Volatile var graphicsQuality: GraphicsQuality = GraphicsQuality.MEDIUM
    @Volatile var cameraMode: CameraMode = CameraMode.CHASE_FAR
    @Volatile var paused: Boolean = false
    @Volatile private var activeCarConfig: CarConfig = CarConfig.defaultFor(CarCatalog.ALL.first())
    @Volatile private var activeCarBlueprint: CarBlueprint = CarCatalog.ALL.first()
    @Volatile private var pendingRaceRequest: Triple<Int, Biome, Int>? = null
    @Volatile private var pendingLobbyConfigs: List<CarConfig> = emptyList()

    private lateinit var shader: LitShader
    private lateinit var carMesh: F1CarMesh
    private lateinit var podiumMesh: MeshBuffer
    private lateinit var podiumRingMesh: MeshBuffer
    private lateinit var gantryLightMesh: MeshBuffer
    private lateinit var particleCubeMesh: MeshBuffer
    private lateinit var skidMarkMesh: MeshBuffer

    private var circuit: CircuitData? = null
    private var totalLaps = 2
    private var currentLevel = 1
    private var currentBiome = Biome.FOREST

    private val racers = ArrayList<CarActor>(4)
    private val bodiesCache = ArrayList<CarCollisionPhysics.BodyState>(4)
    private val particles = Array(140) { Particle3D() }
    private val skidMarks = Array(72) { SkidMark() }
    private var skidWriteIdx = 0
    private var skidCooldown = 0f
    private val rng = Random(7)

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)

    private var viewportWidth = 1280
    private var viewportHeight = 720
    private var lastFrameNs = System.nanoTime()
    private var hudAccum = 0f
    private var showroomAngle = 0f

    // Race timing & collision feedback state
    private var raceClockSec = 0f
    private var countdownSec = 0f
    private var lastLightsStep = -1
    private var goBannerTimer = 0f
    private var ersCharge = 100f
    private var finishReported = false
    private var camX = 0f; private var camY = 6f; private var camZ = -12f
    private var camLookX = 0f; private var camLookY = 1f; private var camLookZ = 4f
    private var currentFov = 58f
    private var camRollDeg = 0f
    private var camShakeStrength = 0f
    private var collisionFxCooldown = 0f
    private var cachedStars = 0
    private var cachedCoins = 0
    private var cachedXp = 0

    fun setPlayerCar(config: CarConfig, blueprint: CarBlueprint) {
        activeCarConfig = config
        activeCarBlueprint = blueprint
        racers.firstOrNull { it.isPlayer }?.config = config
    }

    fun requestStartRace(levelNumber: Int, biome: Biome, laps: Int, rivalConfigs: List<CarConfig> = emptyList()) {
        pendingLobbyConfigs = rivalConfigs
        pendingRaceRequest = Triple(levelNumber, biome, laps)
        sceneMode = SceneMode.RACE
        paused = false
    }

    fun setRewardPreview(stars: Int, coins: Int, xp: Int) {
        cachedStars = stars
        cachedCoins = coins
        cachedXp = xp
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        shader = LitShader()
        carMesh = F1CarMesh()

        podiumMesh = MeshBuilder().apply {
            addCylinderY(0f, -0.45f, 0f, 3.8f, 3.5f, 0.45f, 28, 0.12f, 0.15f, 0.21f)
            addCylinderY(0f, -0.75f, 0f, 5.2f, 4.9f, 0.30f, 28, 0.08f, 0.10f, 0.14f)
            // Reflective showroom floor
            addQuadNormal(-24f, -0.76f, 24f, 24f, -0.76f, 24f, 24f, -0.76f, -24f, -24f, -0.76f, -24f, 0f, 1f, 0f, 0.06f, 0.08f, 0.12f)
            // Subtle showroom rear wall strips
            addBox(-9f, 3.2f, -14f, 0.25f, 7.5f, 0.25f, 1f, 0.17f, 0.12f)
            addBox(9f, 3.2f, -14f, 0.25f, 7.5f, 0.25f, 0f, 0.90f, 1f)
            addBox(0f, 6.8f, -14f, 18.2f, 0.25f, 0.25f, 0.95f, 0.97f, 1f)
        }.build()

        podiumRingMesh = MeshBuilder().apply {
            addCylinderY(0f, -0.01f, 0f, 3.58f, 3.58f, 0.04f, 32, 1f, 1f, 1f, capTop = false)
        }.build()

        gantryLightMesh = MeshBuilder().apply {
            addBox(0f, 0f, 0f, 0.72f, 0.72f, 0.72f, 1f, 1f, 1f)
        }.build()

        particleCubeMesh = MeshBuilder().apply {
            addBox(0f, 0f, 0f, 1f, 1f, 1f, 1f, 1f, 1f)
        }.build()

        skidMarkMesh = MeshBuilder().apply {
            addQuadNormal(-0.18f, 0.04f, 0.55f, 0.18f, 0.04f, 0.55f, 0.18f, 0.04f, -0.55f, -0.18f, 0.04f, -0.55f, 0f, 1f, 0f, 0.04f, 0.04f, 0.05f)
        }.build()

        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportWidth = width.coerceAtLeast(1)
        viewportHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewportWidth, viewportHeight)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now

        val req = pendingRaceRequest
        if (req != null) {
            pendingRaceRequest = null
            initRace(req.first, req.second, req.third)
        }

        when (sceneMode) {
            SceneMode.SHOWROOM -> renderShowroom(dt, interactive = false)
            SceneMode.GARAGE -> renderShowroom(dt, interactive = true)
            SceneMode.RACE -> {
                soundEngine.activeInRace = true
                soundEngine.paused = paused
                if (circuit == null) {
                    initRace(1, Biome.FOREST, 2)
                }
                if (!paused) {
                    stepRace(dt)
                }
                renderRace(dt)
            }
        }
        if (sceneMode != SceneMode.RACE) {
            soundEngine.activeInRace = false
        }
    }

    private fun initRace(levelNumber: Int, biome: Biome, laps: Int) {
        currentLevel = levelNumber
        currentBiome = biome
        totalLaps = laps
        val built = TrackBuilder.build(levelNumber, biome)
        circuit = built

        racers.clear()
        bodiesCache.clear()
        val startS = built.samples[0]
        val startHeading = atan2(startS.tx, startS.tz)

        val player = CarActor(
            isPlayer = true,
            config = activeCarConfig,
            blueprint = activeCarBlueprint,
            aiLaneOffset = 0f,
            baseLaneOffset = 0f,
            aiPaceFactor = 1f
        )
        // Starting grid staggered 2x2 with generous spacing so cars never spawn overlapping
        val gridOffsets = listOf(
            Pair(-3.1f, -12.5f),
            Pair(3.1f, -7.2f),
            Pair(-3.1f, -1.8f),
            Pair(3.1f, 3.6f)
        )
        fun placeOnGrid(actor: CarActor, lat: Float, back: Float, idxHint: Int) {
            actor.x = startS.x + startS.rx * lat + startS.tx * back
            actor.z = startS.z + startS.rz * lat + startS.tz * back
            actor.y = startS.y
            actor.headingRad = startHeading
            actor.body.vx = 0f
            actor.body.vz = 0f
            actor.body.angularVel = 0f
            actor.trackIdx = idxHint
            actor.lap = 1
            actor.nextCheckpoint = 0
            actor.totalProgress = back / 500f
            actor.finished = false
            actor.finishTimeMs = 0L
            actor.lapStartMs = 0L
            actor.bestLapMs = null
        }

        placeOnGrid(player, gridOffsets[0].first, gridOffsets[0].second, built.count - 2)
        racers.add(player)
        bodiesCache.add(player.body)

        val rivalsPool = CarCatalog.ALL.filter { it.id != activeCarBlueprint.id }.take(3)
        val difficultyScale = (0.72f + (levelNumber - 1) * 0.022f).coerceAtMost(0.99f)
        val lobbyOverrides = pendingLobbyConfigs

        for (i in 0 until 3) {
            val bp = rivalsPool.getOrElse(i) { CarCatalog.ALL[i] }
            val cfg = lobbyOverrides.getOrNull(i) ?: CarConfig.defaultFor(bp)
            val lane = when (i) {
                0 -> 3.0f
                1 -> -3.0f
                else -> 1.6f
            }
            val ai = CarActor(
                isPlayer = false,
                config = cfg,
                blueprint = bp,
                aiLaneOffset = lane,
                baseLaneOffset = lane,
                aiPaceFactor = difficultyScale + (i * 0.035f)
            )
            placeOnGrid(ai, gridOffsets[i + 1].first, gridOffsets[i + 1].second, built.count - 1)
            racers.add(ai)
            bodiesCache.add(ai.body)
        }
        CarCollisionPhysics.enforceZeroOverlap(bodiesCache)

        raceClockSec = 0f
        countdownSec = 4.1f // 5 red lights -> GO!
        lastLightsStep = -1
        goBannerTimer = 0f
        ersCharge = 100f
        finishReported = false
        camShakeStrength = 0f
        collisionFxCooldown = 0f
        skidMarks.forEach { it.active = false }
        skidWriteIdx = 0
        skidCooldown = 0f
        cachedStars = 0
        cachedCoins = 0
        cachedXp = 0
        hudAccum = 1f

        // Seed biome ambient particles
        particles.forEachIndexed { idx, p ->
            p.active = idx < graphicsQuality.particleCount
            respawnBiomeParticle(p, player.x, player.y, player.z, built.atmosphere.particleColor)
        }

        // Snap camera immediately behind car
        camX = player.x - sin(player.headingRad) * 10f
        camY = player.y + 4.8f
        camZ = player.z - cos(player.headingRad) * 10f
        camLookX = player.x + sin(player.headingRad) * 5f
        camLookY = player.y + 1.2f
        camLookZ = player.z + cos(player.headingRad) * 5f
    }

    private fun renderShowroom(dt: Float, interactive: Boolean) {
        GLES20.glClearColor(0.043f, 0.055f, 0.078f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val aspect = viewportWidth.toFloat() / viewportHeight.toFloat()
        Matrix.perspectiveM(projMatrix, 0, if (interactive) 42f else 40f, aspect, 0.5f, 90f)

        val angle: Float
        val pitch: Float
        val dist: Float
        val targetX: Float
        val targetY: Float
        if (interactive) {
            angle = input.garageYawOffset
            pitch = input.garagePitchOffset
            dist = input.garageZoom
            targetX = 0f
            targetY = 0.55f
        } else {
            showroomAngle += dt * 0.36f
            angle = showroomAngle + 0.45f
            pitch = 0.27f
            dist = 7.4f
            // Shift car slightly right-of-center on Home so title breathes on the left!
            targetX = -1.1f
            targetY = 0.52f
        }

        val cx = targetX + sin(angle) * cos(pitch) * dist
        val cy = targetY + sin(pitch) * dist + 0.55f
        val cz = cos(angle) * cos(pitch) * dist
        Matrix.setLookAtM(viewMatrix, 0, cx, cy, cz, targetX, targetY, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        shader.beginFrame(
            lightDirX = 0.55f, lightDirY = 0.72f, lightDirZ = 0.42f,
            lightR = 1.0f, lightG = 0.96f, lightB = 0.92f,
            ambR = 0.34f, ambG = 0.38f, ambB = 0.46f,
            camX = cx, camY = cy, camZ = cz,
            fogR = 0.043f, fogG = 0.055f, fogB = 0.078f,
            fogStart = 18f, fogEnd = 52f
        )

        Matrix.setIdentityM(modelMatrix, 0)
        shader.draw(podiumMesh, vpMatrix, modelMatrix, shininess = 48f, specular = 0.45f)
        shader.draw(podiumRingMesh, vpMatrix, modelMatrix, tintArgb = activeCarConfig.accentColor, emissive = 1.35f)

        // Car slowly idling on podium with subtle DRS test in garage
        val drsDemo = if (interactive && input.garageTestDrs) 1f else if (!interactive) (sin(showroomAngle * 2.2f).coerceAtLeast(0f) * 0.4f) else 0f
        Matrix.setIdentityM(modelMatrix, 0)
        carMesh.drawCar(
            shader = shader,
            vpMatrix = vpMatrix,
            carMatrix = modelMatrix,
            config = activeCarConfig,
            steerAngleDeg = if (interactive) sin(System.currentTimeMillis() / 1200.0).toFloat() * 10f else 12f,
            wheelSpinDeg = 0f,
            drsOpenFraction = drsDemo,
            isBraking = interactive && input.garageTestDrs,
            flameIntensity = if (interactive && input.garageTestDrs) 0.85f else 0f,
            drawShadow = true
        )
        shader.endFrame()
    }

    private fun stepRace(dt: Float) {
        val c = circuit ?: return
        val player = racers.firstOrNull { it.isPlayer } ?: return

        // Countdown Lights Out sequence
        if (countdownSec > 0f) {
            countdownSec = (countdownSec - dt).coerceAtLeast(0f)
            val lightStep = when {
                countdownSec > 3.2f -> 1
                countdownSec > 2.5f -> 2
                countdownSec > 1.8f -> 3
                countdownSec > 1.1f -> 4
                countdownSec > 0.4f -> 5
                else -> 0
            }
            if (lightStep != lastLightsStep) {
                lastLightsStep = lightStep
                if (lightStep > 0) soundEngine.playCountdownBeep(false)
                else {
                    soundEngine.playCountdownBeep(true)
                    goBannerTimer = 1.0f
                }
            }
            soundEngine.updateTelemetry(if (input.gas) 0.58f else 0.22f, false, false)
            // Rev wheels slightly while waiting? Keep still on grid
            hudAccum += dt
            if (hudAccum >= 0.05f) {
                hudAccum = 0f
                emitHud(c, player)
            }
            return
        }

        if (goBannerTimer > 0f) goBannerTimer = (goBannerTimer - dt).coerceAtLeast(0f)
        if (collisionFxCooldown > 0f) collisionFxCooldown = (collisionFxCooldown - dt).coerceAtLeast(0f)
        if (camShakeStrength > 0f) camShakeStrength = (camShakeStrength - dt * 2.8f).coerceAtLeast(0f)
        if (skidCooldown > 0f) skidCooldown = (skidCooldown - dt).coerceAtLeast(0f)
        if (!player.finished) raceClockSec += dt

        val stats = player.config.effectiveStats(player.blueprint)
        val maxSpeed = 42f + (stats.topSpeed - 80f) * 0.65f
        val accelRate = 20f + (stats.acceleration - 80f) * 0.42f
        val baseGrip = 0.82f + (stats.downforce - 80f) * 0.011f
        val ersRechargeRate = 9f + (stats.ersRecharge - 80f) * 0.28f

        val pressingGas = input.gas && !player.finished
        val pressingBrake = input.brake && !player.finished
        val pressingRev = input.reverse && !player.finished
        val steerInput = (if (input.steerLeft) 1f else 0f) - (if (input.steerRight) 1f else 0f)
        val wantsDrs = input.drsBoost && ersCharge > 4f && pressingGas && !pressingBrake && !player.finished

        if (wantsDrs) {
            ersCharge = (ersCharge - dt * 28f).coerceAtLeast(0f)
            player.drsOpen = (player.drsOpen + dt * 5f).coerceAtMost(1f)
        } else {
            val rechargeBonus = if (pressingBrake) 2.2f else 1.0f
            ersCharge = (ersCharge + dt * ersRechargeRate * rechargeBonus).coerceAtMost(100f)
            player.drsOpen = (player.drsOpen - dt * 4f).coerceAtLeast(0f)
        }
        player.isBraking = pressingBrake

        // SINGLE PHYSICS SOURCE OF TRUTH: 2-substep fixed physics loop (dt already clamped <= 0.05s)
        val substeps = 2
        val subDt = dt / substeps
        repeat(substeps) {
            // 1) Update Player target velocity vector & steering
            val proj = c.project(player.x, player.z, player.trackIdx)
            player.trackIdx = proj.index
            player.y = proj.y
            player.onIce = proj.sample.isIceZone

            val surfaceGrip = if (player.onIce) {
                (0.45f + player.config.tireCompound.snowGripBonus).coerceIn(0.32f, 0.88f)
            } else {
                (baseGrip + player.config.tireCompound.dryGripBonus * 0.35f).coerceIn(0.75f, 1.25f)
            }
            val effectiveMaxSpeed = maxSpeed * (if (wantsDrs) 1.22f else 1.0f)

            val fx = sin(player.headingRad)
            val fz = cos(player.headingRad)
            val rx = fz
            val rz = -fx
            var forwardSpeed = player.body.vx * fx + player.body.vz * fz
            var lateralSpeed = player.body.vx * rx + player.body.vz * rz

            when {
                // Dedicated BRAKE: strong braking friction WITHOUT immediately reversing!
                pressingBrake -> {
                    val brakeForce = 38f * surfaceGrip
                    forwardSpeed = when {
                        forwardSpeed > 0f -> (forwardSpeed - brakeForce * subDt).coerceAtLeast(0f)
                        forwardSpeed < 0f -> (forwardSpeed + brakeForce * subDt).coerceAtMost(0f)
                        else -> 0f
                    }
                }
                pressingGas -> {
                    val boostMult = if (wantsDrs) 1.48f else 1.0f
                    forwardSpeed = (forwardSpeed + accelRate * boostMult * subDt).coerceAtMost(effectiveMaxSpeed)
                }
                pressingRev -> {
                    forwardSpeed = (forwardSpeed - 20f * subDt).coerceAtLeast(-16f)
                }
                else -> {
                    forwardSpeed *= (1f - 0.55f * subDt).coerceAtLeast(0f)
                    if (abs(forwardSpeed) < 0.2f) forwardSpeed = 0f
                }
            }

            // Lateral tire grip damps knockback slides while keeping realistic sideways bumps
            lateralSpeed *= (1f - (8.5f * surfaceGrip) * subDt).coerceIn(0f, 1f)

            val speedFactor = (abs(forwardSpeed) / 14f).coerceIn(0f, 1f)
            val highSpeedStability = 1f - (abs(forwardSpeed) / 92f).coerceIn(0f, 0.32f)
            val turnSign = if (forwardSpeed >= -0.5f) 1f else -1f
            val turnRate = 1.95f * surfaceGrip * speedFactor * highSpeedStability
            player.headingRad += (steerInput * turnRate * turnSign + player.body.angularVel) * subDt
            player.body.angularVel *= (1f - 6.5f * subDt).coerceIn(0f, 1f)
            player.steerVisual += (steerInput * 28f - player.steerVisual) * (subDt * 12f).coerceAtMost(1f)
            camRollDeg += (-steerInput * 3.8f * speedFactor - camRollDeg) * (subDt * 6f).coerceAtMost(1f)

            player.body.vx = fx * forwardSpeed + rx * lateralSpeed
            player.body.vz = fz * forwardSpeed + rz * lateralSpeed
            player.wheelSpin += forwardSpeed * subDt * 88f

            // 2) Update AI steering & target laneOffset ONLY (never overwriting position!)
            for (ai in racers) {
                if (ai.isPlayer) continue
                stepAiForces(c, ai, subDt, maxSpeed)
            }

            // 3) Integrate positions for ALL cars
            for (actor in racers) {
                actor.body.x += actor.body.vx * subDt
                actor.body.z += actor.body.vz * subDt
            }

            // 4) Strict Pairwise Dual-Circle Car-to-Car Collision Resolution + Impulse
            val collisions = CarCollisionPhysics.resolveAllCollisions(bodiesCache, applyImpulses = true)
            if (collisions.isNotEmpty() && collisionFxCooldown <= 0f) {
                val strongest = collisions.maxByOrNull { it.impactSpeed }!!
                if (strongest.impactSpeed > 1.2f) {
                    collisionFxCooldown = 0.13f
                    val intensity = (strongest.impactSpeed / 22f).coerceIn(0.2f, 1.0f)
                    spawnBurst(strongest.contactX, player.y + 0.45f, strongest.contactZ, 0xFFFFD166L, 6)
                    if (strongest.involvesPlayer) {
                        soundEngine.playCollisionImpact(intensity)
                        camShakeStrength = (camShakeStrength + intensity * 0.42f).coerceAtMost(0.55f)
                    }
                }
            }

            // 5) Track Barrier Containment for ALL racers inside substep
            val maxLat = c.halfWidth + 2.55f
            for (actor in racers) {
                val postProj = c.project(actor.x, actor.z, actor.trackIdx)
                actor.trackIdx = postProj.index
                actor.y = postProj.y
                if (abs(postProj.lateralOffset) > maxLat) {
                    val clampedLat = postProj.lateralOffset.coerceIn(-maxLat, maxLat)
                    actor.x = postProj.sample.x + postProj.sample.rx * clampedLat
                    actor.z = postProj.sample.z + postProj.sample.rz * clampedLat
                    val wallDot = actor.body.vx * postProj.sample.rx + actor.body.vz * postProj.sample.rz
                    actor.body.vx -= postProj.sample.rx * wallDot * 1.25f
                    actor.body.vz -= postProj.sample.rz * wallDot * 1.25f
                    actor.body.vx *= 0.88f
                    actor.body.vz *= 0.88f
                    if (actor.isPlayer && collisionFxCooldown <= 0f) {
                        collisionFxCooldown = 0.14f
                        spawnBurst(actor.x, actor.y + 0.35f, actor.z, 0xFFFFB300L, 4)
                        soundEngine.playCollisionImpact(0.45f)
                        camShakeStrength = (camShakeStrength + 0.22f).coerceAtMost(0.5f)
                    }
                }
            }
        }

        // 6) Post-Step Assertion / Relaxation Clamp so final rendered meshes NEVER overlap
        CarCollisionPhysics.enforceZeroOverlap(bodiesCache, maxPasses = 12)

        // Checkpoints, laps & wrong-way status
        val finalPlayerProj = c.project(player.x, player.z, player.trackIdx)
        val fwdDot = sin(player.headingRad) * finalPlayerProj.sample.tx + cos(player.headingRad) * finalPlayerProj.sample.tz
        player.wrongWay = fwdDot < -0.35f && abs(player.speed) > 2f
        for (actor in racers) {
            updateCheckpointsAndLaps(c, actor)
        }

        // Brake tire smoke + pooled asphalt skid marks
        val pSpeed = abs(player.speed)
        if ((pressingBrake || abs(player.body.angularVel) > 0.7f) && pSpeed > 10f) {
            val rx = cos(player.headingRad); val rz = -sin(player.headingRad)
            val rearX = player.x - sin(player.headingRad) * 1.55f
            val rearZ = player.z - cos(player.headingRad) * 1.55f
            if (rng.nextFloat() > 0.35f) {
                spawnBurst(rearX + rx * 0.85f, player.y + 0.15f, rearZ + rz * 0.85f, 0xFFDCE4EEL, 1)
                spawnBurst(rearX - rx * 0.85f, player.y + 0.15f, rearZ - rz * 0.85f, 0xFFDCE4EEL, 1)
            }
            if (skidCooldown <= 0f) {
                skidCooldown = 0.045f
                val hDeg = Math.toDegrees(player.headingRad.toDouble()).toFloat()
                pushSkidMark(rearX + rx * 0.88f, player.y, rearZ + rz * 0.88f, hDeg)
                pushSkidMark(rearX - rx * 0.88f, player.y, rearZ - rz * 0.88f, hDeg)
            }
        }
        for (s in skidMarks) {
            if (s.active) {
                s.alpha -= dt * 0.11f
                if (s.alpha <= 0.02f) s.active = false
            }
        }

        // Update sound telemetry
        val speedKmh = pSpeed * 5.2f
        val rpmNorm = ((speedKmh % 44f) / 44f * 0.65f + (speedKmh / 330f) * 0.35f).coerceIn(0.14f, 1.0f)
        soundEngine.updateTelemetry(rpmNorm, player.isBraking, wantsDrs)

        // Step biome + FX particles
        stepParticles(dt, player, c.atmosphere.particleColor)

        // Check player finish
        if (player.finished && !finishReported) {
            finishReported = true
            val pos = computePosition(player)
            val bestLap = player.bestLapMs ?: player.finishTimeMs
            onRaceFinished(pos, player.finishTimeMs, bestLap)
        }

        hudAccum += dt
        if (hudAccum >= 0.05f) {
            hudAccum = 0f
            emitHud(c, player)
        }
    }

    private fun pushSkidMark(x: Float, y: Float, z: Float, headingDeg: Float) {
        val m = skidMarks[skidWriteIdx]
        skidWriteIdx = (skidWriteIdx + 1) % skidMarks.size
        m.active = true
        m.x = x; m.y = y; m.z = z
        m.headingDeg = headingDeg
        m.alpha = 0.58f
    }

    /**
     * AI only updates target steering angle, laneOffset (for overtaking/avoidance),
     * and velocity vector — NEVER writes position directly so collision separation holds!
     */
    private fun stepAiForces(c: CircuitData, ai: CarActor, subDt: Float, referenceMaxSpeed: Float) {
        // Gentle avoidance nudge if another car is close ahead
        var avoidBias = 0f
        val afx = sin(ai.headingRad); val afz = cos(ai.headingRad)
        val arx = afz; val arz = -afx
        for (other in racers) {
            if (other === ai) continue
            val dx = other.x - ai.x; val dz = other.z - ai.z
            val ahead = dx * afx + dz * afz
            val side = dx * arx + dz * arz
            if (ahead in 0.5f..11.5f && abs(side) < 3.6f) {
                avoidBias += if (side >= 0f) -3.4f else 3.4f
            }
        }
        val desiredLane = (ai.baseLaneOffset + avoidBias).coerceIn(-c.halfWidth + 2.8f, c.halfWidth - 2.8f)
        ai.aiLaneOffset += (desiredLane - ai.aiLaneOffset) * (subDt * 2.5f).coerceAtMost(1f)

        val targetIdx = (ai.trackIdx + 6) % c.count
        val targetS = c.samples[targetIdx]
        val tx = targetS.x + targetS.rx * ai.aiLaneOffset
        val tz = targetS.z + targetS.rz * ai.aiLaneOffset
        val desiredAngle = atan2(tx - ai.x, tz - ai.z)
        var angleDiff = desiredAngle - ai.headingRad
        while (angleDiff > PI.toFloat()) angleDiff -= (2f * PI.toFloat())
        while (angleDiff < -PI.toFloat()) angleDiff += (2f * PI.toFloat())

        ai.headingRad += (angleDiff.coerceIn(-2.4f, 2.4f) + ai.body.angularVel) * subDt
        ai.body.angularVel *= (1f - 6.5f * subDt).coerceIn(0f, 1f)
        ai.steerVisual = (angleDiff * 40f).coerceIn(-26f, 26f)

        val cornerSlow = (1f - abs(targetS.curvature) * 1.45f).coerceIn(0.58f, 1.0f)
        val targetSpeed = referenceMaxSpeed * ai.aiPaceFactor * cornerSlow
        val fx = sin(ai.headingRad); val fz = cos(ai.headingRad)
        val rx = fz; val rz = -fx
        var fwd = ai.body.vx * fx + ai.body.vz * fz
        var lat = ai.body.vx * rx + ai.body.vz * rz
        fwd += (targetSpeed - fwd) * (subDt * 2.4f).coerceAtMost(1f)
        lat *= (1f - 7.5f * subDt).coerceIn(0f, 1f)

        ai.body.vx = fx * fwd + rx * lat
        ai.body.vz = fz * fwd + rz * lat
        ai.isBraking = fwd > targetSpeed + 4f
        ai.drsOpen = if (abs(targetS.curvature) < 0.03f && fwd > referenceMaxSpeed * 0.78f) 1f else 0f
        ai.wheelSpin += fwd * subDt * 88f
    }

    private fun updateCheckpointsAndLaps(c: CircuitData, actor: CarActor) {
        val cpTargetIdx = c.checkpointIndices[actor.nextCheckpoint]
        val distIdx = abs(actor.trackIdx - cpTargetIdx)
        val wrappedDist = minOf(distIdx, c.count - distIdx)
        if (wrappedDist <= 9) {
            if (actor.nextCheckpoint == 3) {
                val nowMs = (raceClockSec * 1000f).toLong()
                val lapMs = (nowMs - actor.lapStartMs).coerceAtLeast(1000L)
                if (actor.bestLapMs == null || lapMs < actor.bestLapMs!!) {
                    actor.bestLapMs = lapMs
                }
                actor.lapStartMs = nowMs
                if (actor.lap >= totalLaps) {
                    if (!actor.finished) {
                        actor.finished = true
                        actor.finishTimeMs = nowMs
                    }
                } else {
                    actor.lap += 1
                    actor.nextCheckpoint = 0
                }
            } else {
                actor.nextCheckpoint += 1
            }
        }
        val normalizedLap = (actor.trackIdx.toFloat() / c.count.toFloat())
        // Handle starting just behind line cleanly
        val adjFrac = if (actor.nextCheckpoint == 0 && normalizedLap > 0.85f) normalizedLap - 1f else normalizedLap
        actor.totalProgress = (actor.lap - 1) + adjFrac.coerceIn(-0.15f, 1.0f)
    }

    private fun computePosition(player: CarActor): Int {
        var pos = 1
        for (r in racers) {
            if (!r.isPlayer && r.totalProgress > player.totalProgress) pos++
        }
        return pos
    }

    private fun spawnBurst(x: Float, y: Float, z: Float, color: Long, count: Int) {
        var spawned = 0
        for (p in particles) {
            if (!p.active && spawned < count) {
                p.active = true
                p.x = x; p.y = y; p.z = z
                p.vx = (rng.nextFloat() - 0.5f) * 5f
                p.vy = 1.2f + rng.nextFloat() * 3.5f
                p.vz = (rng.nextFloat() - 0.5f) * 5f
                p.life = 0f
                p.maxLife = 0.25f + rng.nextFloat() * 0.25f
                p.size = 0.16f + rng.nextFloat() * 0.18f
                p.colorArgb = color
                spawned++
            }
        }
    }

    private fun respawnBiomeParticle(p: Particle3D, px: Float, py: Float, pz: Float, color: Long) {
        p.x = px + (rng.nextFloat() - 0.5f) * 44f
        p.y = py + 1.5f + rng.nextFloat() * 14f
        p.z = pz + (rng.nextFloat() - 0.5f) * 44f
        p.vx = (rng.nextFloat() - 0.5f) * 3.2f
        p.vy = -1.6f - rng.nextFloat() * 2.0f
        p.vz = (rng.nextFloat() - 0.5f) * 3.2f
        p.life = 0f
        p.maxLife = 3.5f + rng.nextFloat() * 2.5f
        p.size = 0.18f + rng.nextFloat() * 0.14f
        p.colorArgb = color
    }

    private fun stepParticles(dt: Float, player: CarActor, biomeColor: Long) {
        val targetAmbient = graphicsQuality.particleCount
        for (i in particles.indices) {
            val p = particles[i]
            if (!p.active) {
                if (i < targetAmbient) {
                    p.active = true
                    respawnBiomeParticle(p, player.x, player.y, player.z, biomeColor)
                }
                continue
            }
            p.life += dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.z += p.vz * dt
            if (p.life >= p.maxLife || p.y < player.y - 2f) {
                if (i < targetAmbient) {
                    respawnBiomeParticle(p, player.x, player.y, player.z, biomeColor)
                } else {
                    p.active = false
                }
            }
        }
    }

    private fun renderRace(dt: Float) {
        val c = circuit ?: return
        val player = racers.firstOrNull { it.isPlayer } ?: return
        val atm = c.atmosphere

        GLES20.glClearColor(atm.skyTopR, atm.skyTopG, atm.skyTopB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // Dynamic Camera with speed FOV zoom & tilt
        val speedRatio = (abs(player.speed) / 58f).coerceIn(0f, 1.2f)
        val targetFov = when (cameraMode) {
            CameraMode.CHASE_FAR -> 56f + speedRatio * 14f + player.drsOpen * 7f
            CameraMode.CHASE_CLOSE -> 60f + speedRatio * 14f + player.drsOpen * 8f
            CameraMode.COCKPIT_TCAM -> 66f + speedRatio * 12f + player.drsOpen * 8f
        }
        currentFov += (targetFov - currentFov) * (dt * 7f).coerceAtMost(1f)
        val aspect = viewportWidth.toFloat() / viewportHeight.toFloat()
        Matrix.perspectiveM(projMatrix, 0, currentFov, aspect, 0.4f, graphicsQuality.drawDistance)

        val fwdX = sin(player.headingRad)
        val fwdZ = cos(player.headingRad)
        val (backDist, upHeight, lookAhead) = when (cameraMode) {
            CameraMode.CHASE_FAR -> Triple(9.8f, 4.3f, 8f)
            CameraMode.CHASE_CLOSE -> Triple(6.4f, 2.75f, 9f)
            CameraMode.COCKPIT_TCAM -> Triple(0.15f, 1.38f, 14f)
        }
        val tCamX = player.x - fwdX * backDist
        val tCamY = player.y + upHeight
        val tCamZ = player.z - fwdZ * backDist
        val tLookX = player.x + fwdX * lookAhead
        val tLookY = player.y + if (cameraMode == CameraMode.COCKPIT_TCAM) 1.15f else 1.25f
        val tLookZ = player.z + fwdZ * lookAhead

        val smooth = if (cameraMode == CameraMode.COCKPIT_TCAM) 1f else (dt * 8.5f).coerceAtMost(1f)
        camX += (tCamX - camX) * smooth
        camY += (tCamY - camY) * smooth
        camZ += (tCamZ - camZ) * smooth
        camLookX += (tLookX - camLookX) * smooth
        camLookY += (tLookY - camLookY) * smooth
        camLookZ += (tLookZ - camLookZ) * smooth

        val shakeX = if (camShakeStrength > 0.01f) (rng.nextFloat() - 0.5f) * camShakeStrength * 1.4f else 0f
        val shakeY = if (camShakeStrength > 0.01f) (rng.nextFloat() - 0.5f) * camShakeStrength * 0.9f else 0f
        val rollRad = Math.toRadians(camRollDeg.toDouble()).toFloat()
        val upX = sin(rollRad) * fwdZ
        val upZ = -sin(rollRad) * fwdX
        Matrix.setLookAtM(viewMatrix, 0, camX + shakeX, camY + shakeY, camZ, camLookX + shakeX * 0.5f, camLookY, camLookZ, upX, 1f, upZ)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        shader.beginFrame(
            lightDirX = atm.lightDirX, lightDirY = atm.lightDirY, lightDirZ = atm.lightDirZ,
            lightR = atm.lightR, lightG = atm.lightG, lightB = atm.lightB,
            ambR = atm.ambR, ambG = atm.ambG, ambB = atm.ambB,
            camX = camX, camY = camY, camZ = camZ,
            fogR = atm.fogR, fogG = atm.fogG, fogB = atm.fogB,
            fogStart = graphicsQuality.drawDistance * 0.28f,
            fogEnd = graphicsQuality.drawDistance * 0.96f
        )

        Matrix.setIdentityM(modelMatrix, 0)
        shader.draw(c.groundMesh, vpMatrix, modelMatrix, shininess = 4f, specular = 0.05f)
        shader.draw(c.asphaltMesh, vpMatrix, modelMatrix, shininess = 18f, specular = 0.20f)
        shader.draw(c.curbMesh, vpMatrix, modelMatrix, shininess = 10f, specular = 0.12f)
        shader.draw(c.barrierMesh, vpMatrix, modelMatrix, shininess = 16f, specular = 0.22f)
        shader.draw(c.propsMesh, vpMatrix, modelMatrix, shininess = 8f, specular = 0.10f)
        shader.draw(c.gantryMesh, vpMatrix, modelMatrix, shininess = 24f, specular = 0.3f)

        // 5 Lights-Out red orbs on gantry!
        val activeLights = if (countdownSec > 0.4f) lastLightsStep.coerceIn(0, 5) else 0
        c.lightOrbPositions.forEachIndexed { idx, (ox, oy, oz) ->
            val lit = idx < activeLights
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, ox, oy, oz)
            val col = if (lit) 0xFFFF1A10L else 0xFF281214L
            shader.draw(gantryLightMesh, vpMatrix, modelMatrix, tintArgb = col, emissive = if (lit) 2.4f else 0.05f)
        }

        // Draw asphalt tire skid marks
        for (s in skidMarks) {
            if (!s.active) continue
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, s.x, s.y, s.z)
            Matrix.rotateM(modelMatrix, 0, s.headingDeg, 0f, 1f, 0f)
            shader.draw(skidMarkMesh, vpMatrix, modelMatrix, shininess = 1f, specular = 0f, alphaOverride = s.alpha)
        }

        // Draw all F1 cars
        for (actor in racers) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, actor.x, actor.y, actor.z)
            Matrix.rotateM(modelMatrix, 0, Math.toDegrees(actor.headingRad.toDouble()).toFloat(), 0f, 1f, 0f)
            val flame = when {
                actor.drsOpen > 0.2f -> 0.95f
                actor.speed > 26f && !actor.isBraking -> 0.45f
                else -> 0f
            }
            carMesh.drawCar(
                shader = shader,
                vpMatrix = vpMatrix,
                carMatrix = modelMatrix,
                config = actor.config,
                steerAngleDeg = actor.steerVisual,
                wheelSpinDeg = actor.wheelSpin,
                drsOpenFraction = actor.drsOpen,
                isBraking = actor.isBraking,
                flameIntensity = flame,
                drawShadow = graphicsQuality.enableShadows
            )
        }

        // Draw particles
        val limit = if (graphicsQuality == GraphicsQuality.LOW) 40 else particles.size
        for (i in 0 until limit) {
            val p = particles[i]
            if (!p.active) continue
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, p.x, p.y, p.z)
            Matrix.scaleM(modelMatrix, 0, p.size, p.size, p.size)
            shader.draw(particleCubeMesh, vpMatrix, modelMatrix, tintArgb = p.colorArgb, emissive = 0.65f, specular = 0f, alphaOverride = 0.8f)
        }

        shader.endFrame()
    }

    private fun emitHud(c: CircuitData, player: CarActor) {
        val speedKmh = (abs(player.speed) * 5.2f).toInt().coerceIn(0, 355)
        val gear = when {
            player.speed < -0.5f -> 0 // R
            speedKmh < 55 -> 1
            speedKmh < 96 -> 2
            speedKmh < 138 -> 3
            speedKmh < 178 -> 4
            speedKmh < 216 -> 5
            speedKmh < 252 -> 6
            speedKmh < 288 -> 7
            else -> 8
        }
        val rpm = if (gear == 0) 0.45f else ((speedKmh % 42) / 42f * 0.65f + (gear / 8f) * 0.35f).coerceIn(0.12f, 1f)
        val raceMs = (raceClockSec * 1000f).toLong()

        var minX = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE
        var minZ = Float.MAX_VALUE; var maxZ = -Float.MAX_VALUE
        for (s in c.samples) {
            if (s.x < minX) minX = s.x
            if (s.x > maxX) maxX = s.x
            if (s.z < minZ) minZ = s.z
            if (s.z > maxZ) maxZ = s.z
        }
        val span = maxOf(maxX - minX, maxZ - minZ).coerceAtLeast(1f)
        val padX = (span - (maxX - minX)) * 0.5f
        val padZ = (span - (maxZ - minZ)) * 0.5f
        val dots = racers.map { r ->
            MiniMapDot(
                x = (r.x - minX + padX) / span,
                y = (r.z - minZ + padZ) / span,
                colorHex = if (r.isPlayer) 0xFF00E5FFL else r.config.bodyColor,
                isPlayer = r.isPlayer
            )
        }

        onHudUpdate(
            RaceHudState(
                levelNumber = currentLevel,
                biome = currentBiome,
                speedKmh = speedKmh,
                gear = gear,
                rpmFraction = rpm,
                ersCharge = ersCharge,
                isDrsActive = player.drsOpen > 0.25f,
                isBraking = player.isBraking,
                isReversing = player.speed < -0.5f,
                lap = player.lap.coerceAtMost(totalLaps),
                totalLaps = totalLaps,
                checkpointIndex = player.nextCheckpoint + 1,
                totalCheckpoints = 4,
                position = computePosition(player),
                totalRacers = racers.size,
                raceTimeMs = if (player.finished) player.finishTimeMs else raceMs,
                currentLapMs = (raceMs - player.lapStartMs).coerceAtLeast(0L),
                bestLapMs = player.bestLapMs,
                wrongWay = player.wrongWay,
                onIceZone = player.onIce,
                lightsOutStep = if (countdownSec > 0.4f) lastLightsStep.coerceAtLeast(0) else 0,
                countdownActive = countdownSec > 0.4f,
                goBannerActive = goBannerTimer > 0f,
                finished = player.finished,
                finishStars = cachedStars,
                coinsEarned = cachedCoins,
                xpEarned = cachedXp,
                paused = paused,
                miniMapTrack = c.miniMapNormalized,
                miniMapDots = dots
            )
        )
    }
}
