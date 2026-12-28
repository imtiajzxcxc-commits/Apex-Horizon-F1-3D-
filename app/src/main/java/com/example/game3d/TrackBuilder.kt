package com.example.game3d

import com.example.model.Biome
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

data class TrackSample(
    val x: Float,
    val y: Float,
    val z: Float,
    val tx: Float, // unit forward tangent X
    val tz: Float, // unit forward tangent Z
    val rx: Float, // unit right vector X
    val rz: Float, // unit right vector Z
    val curvature: Float,
    val isIceZone: Boolean
)

data class TrackProjection(
    val index: Int,
    val lateralOffset: Float, // signed: + right, - left
    val y: Float,
    val headingRad: Float,
    val sample: TrackSample
)

data class BiomeAtmosphere(
    val skyTopR: Float, val skyTopG: Float, val skyTopB: Float,
    val fogR: Float, val fogG: Float, val fogB: Float,
    val lightDirX: Float, val lightDirY: Float, val lightDirZ: Float,
    val lightR: Float, val lightG: Float, val lightB: Float,
    val ambR: Float, val ambG: Float, val ambB: Float,
    val particleColor: Long
)

class CircuitData(
    val levelNumber: Int,
    val biome: Biome,
    val samples: List<TrackSample>,
    val halfWidth: Float,
    val asphaltMesh: MeshBuffer,
    val curbMesh: MeshBuffer,
    val barrierMesh: MeshBuffer,
    val groundMesh: MeshBuffer,
    val propsMesh: MeshBuffer,
    val gantryMesh: MeshBuffer,
    val lightOrbPositions: List<Triple<Float, Float, Float>>,
    val atmosphere: BiomeAtmosphere,
    val checkpointIndices: IntArray,
    val miniMapNormalized: List<Pair<Float, Float>>
) {
    val count: Int get() = samples.size

    fun project(x: Float, z: Float, hintIndex: Int): TrackProjection {
        val n = samples.size
        var bestIdx = hintIndex.mod(n)
        var bestDistSq = Float.MAX_VALUE
        // Search local window around hint for O(1) speed
        val window = 28
        for (offset in -window..window) {
            val idx = (hintIndex + offset).mod(n)
            val s = samples[idx]
            val dx = x - s.x
            val dz = z - s.z
            val d2 = dx * dx + dz * dz
            if (d2 < bestDistSq) {
                bestDistSq = d2
                bestIdx = idx
            }
        }
        // Fallback full search if far away
        if (bestDistSq > 1400f) {
            for (i in 0 until n) {
                val s = samples[i]
                val dx = x - s.x
                val dz = z - s.z
                val d2 = dx * dx + dz * dz
                if (d2 < bestDistSq) {
                    bestDistSq = d2
                    bestIdx = i
                }
            }
        }
        val s = samples[bestIdx]
        val dx = x - s.x
        val dz = z - s.z
        val lateral = dx * s.rx + dz * s.rz
        val heading = atan2(s.tx, s.tz)
        return TrackProjection(bestIdx, lateral, s.y, heading, s)
    }
}

object TrackBuilder {

    fun build(levelNumber: Int, biome: Biome): CircuitData {
        val rng = Random(levelNumber * 7919L + 1337L)
        val numPoints = 180
        val complexity = 1 + ((levelNumber - 1) % 8)
        val halfWidth = (10.5f - (complexity * 0.18f)).coerceAtLeast(8.8f)

        // Harmonic polar closed curve guarantees zero self-intersections while giving
        // authentic F1 sweeping bends, chicanes, and long DRS straights!
        val baseRadius = 115f + (complexity * 7f)
        val h2 = 20f + rng.nextFloat() * (14f + complexity * 2.5f)
        val h3 = 10f + rng.nextFloat() * (12f + complexity * 2.0f)
        val h4 = if (complexity >= 2) 6f + rng.nextFloat() * (8f + complexity * 1.2f) else 0f
        val h5 = if (complexity >= 4) 4f + rng.nextFloat() * 7f else 0f
        val p2 = rng.nextFloat() * 6.28f
        val p3 = rng.nextFloat() * 6.28f
        val p4 = rng.nextFloat() * 6.28f
        val p5 = rng.nextFloat() * 6.28f
        val elevAmp = when (biome) {
            Biome.FOREST -> 2.8f + complexity * 0.4f
            Biome.DESERT -> 1.8f + complexity * 0.3f
            Biome.SNOW -> 4.2f + complexity * 0.55f
        }
        val elevPhase = rng.nextFloat() * 6.28f

        val rawX = FloatArray(numPoints)
        val rawY = FloatArray(numPoints)
        val rawZ = FloatArray(numPoints)
        for (i in 0 until numPoints) {
            val t = (i.toFloat() / numPoints) * (2f * PI.toFloat())
            val rad = baseRadius +
                sin(2f * t + p2) * h2 +
                sin(3f * t + p3) * h3 +
                sin(4f * t + p4) * h4 +
                sin(5f * t + p5) * h5
            rawX[i] = cos(t) * rad * 1.22f
            rawZ[i] = sin(t) * rad * 0.90f
            // Keep start/finish straight flat near index 0
            val startFade = (sin(t * 0.5f)).let { it * it }
            rawY[i] = (sin(2f * t + elevPhase) * 0.65f + cos(3f * t) * 0.35f) * elevAmp * startFade
        }

        val samples = ArrayList<TrackSample>(numPoints)
        for (i in 0 until numPoints) {
            val prev = (i - 1 + numPoints) % numPoints
            val next = (i + 1) % numPoints
            val txRaw = rawX[next] - rawX[prev]
            val tzRaw = rawZ[next] - rawZ[prev]
            val tLen = sqrt(txRaw * txRaw + tzRaw * tzRaw).coerceAtLeast(1e-4f)
            val tx = txRaw / tLen
            val tz = tzRaw / tLen
            val rx = -tz
            val rz = tx

            // Curvature estimate for placing 3D red/white rumble curbs
            val prev2 = (i - 3 + numPoints) % numPoints
            val next2 = (i + 3) % numPoints
            val ax = rawX[i] - rawX[prev2]; val az = rawZ[i] - rawZ[prev2]
            val bx = rawX[next2] - rawX[i]; val bz = rawZ[next2] - rawZ[i]
            val cross = ax * bz - az * bx
            val denom = (hypot(ax, az) * hypot(bx, bz)).coerceAtLeast(1e-3f)
            val curv = cross / denom

            val iceZone = biome == Biome.SNOW && ((i in 40..58) || (i in 118..136))
            samples.add(TrackSample(rawX[i], rawY[i], rawZ[i], tx, tz, rx, rz, curv, iceZone))
        }

        val asphalt = MeshBuilder()
        val curbs = MeshBuilder()
        val barriers = MeshBuilder()
        val props = MeshBuilder()

        val asphaltCol = when (biome) {
            Biome.FOREST -> Triple(0.16f, 0.17f, 0.19f)
            Biome.DESERT -> Triple(0.19f, 0.17f, 0.16f)
            Biome.SNOW -> Triple(0.19f, 0.22f, 0.26f)
        }

        for (i in 0 until numPoints) {
            val s0 = samples[i]
            val s1 = samples[(i + 1) % numPoints]

            val lx0 = s0.x - s0.rx * halfWidth; val lz0 = s0.z - s0.rz * halfWidth
            val rx0 = s0.x + s0.rx * halfWidth; val rz0 = s0.z + s0.rz * halfWidth
            val lx1 = s1.x - s1.rx * halfWidth; val lz1 = s1.z - s1.rz * halfWidth
            val rx1 = s1.x + s1.rx * halfWidth; val rz1 = s1.z + s1.rz * halfWidth

            // Slight alternating sheen + ice patch blue sheen
            val alt = if (i % 2 == 0) 1.0f else 0.94f
            val ar = if (s0.isIceZone) 0.44f * alt else asphaltCol.first * alt
            val ag = if (s0.isIceZone) 0.68f * alt else asphaltCol.second * alt
            val ab = if (s0.isIceZone) 0.86f * alt else asphaltCol.third * alt
            asphalt.addQuadNormal(lx0, s0.y, lz0, rx0, s0.y, rz0, rx1, s1.y, rz1, lx1, s1.y, lz1, 0f, 1f, 0f, ar, ag, ab)

            // Crisp white edge lines
            val lw = 0.35f
            asphalt.addQuadNormal(
                s0.x - s0.rx * (halfWidth - 0.1f), s0.y + 0.025f, s0.z - s0.rz * (halfWidth - 0.1f),
                s0.x - s0.rx * (halfWidth - 0.1f - lw), s0.y + 0.025f, s0.z - s0.rz * (halfWidth - 0.1f - lw),
                s1.x - s1.rx * (halfWidth - 0.1f - lw), s1.y + 0.025f, s1.z - s1.rz * (halfWidth - 0.1f - lw),
                s1.x - s1.rx * (halfWidth - 0.1f), s1.y + 0.025f, s1.z - s1.rz * (halfWidth - 0.1f),
                0f, 1f, 0f, 0.92f, 0.94f, 0.96f
            )
            asphalt.addQuadNormal(
                s0.x + s0.rx * (halfWidth - 0.1f - lw), s0.y + 0.025f, s0.z + s0.rz * (halfWidth - 0.1f - lw),
                s0.x + s0.rx * (halfWidth - 0.1f), s0.y + 0.025f, s0.z + s0.rz * (halfWidth - 0.1f),
                s1.x + s1.rx * (halfWidth - 0.1f), s1.y + 0.025f, s1.z + s1.rz * (halfWidth - 0.1f),
                s1.x + s1.rx * (halfWidth - 0.1f - lw), s1.y + 0.025f, s1.z + s1.rz * (halfWidth - 0.1f - lw),
                0f, 1f, 0f, 0.92f, 0.94f, 0.96f
            )

            // Start / Finish checkered strip around index 0
            if (i == 0 || i == numPoints - 1) {
                val stripes = 8
                for (k in 0 until stripes) {
                    val f0 = -1f + (2f * k / stripes)
                    val f1 = -1f + (2f * (k + 1) / stripes)
                    val white = (k + i) % 2 == 0
                    val c = if (white) 0.96f else 0.08f
                    asphalt.addQuadNormal(
                        s0.x + s0.rx * (halfWidth * f0), s0.y + 0.045f, s0.z + s0.rz * (halfWidth * f0),
                        s0.x + s0.rx * (halfWidth * f1), s0.y + 0.045f, s0.z + s0.rz * (halfWidth * f1),
                        s1.x + s1.rx * (halfWidth * f1), s1.y + 0.045f, s1.z + s1.rz * (halfWidth * f1),
                        s1.x + s1.rx * (halfWidth * f0), s1.y + 0.045f, s1.z + s1.rz * (halfWidth * f0),
                        0f, 1f, 0f, c, c, c
                    )
                }
            }

            // 3D Red-and-White Rumble Curbs on curved sections & always near corners
            if (abs(s0.curvature) > 0.045f || i % 10 in 0..3) {
                val isRed = i % 2 == 0
                val cr = if (isRed) 0.94f else 0.95f
                val cg = if (isRed) 0.14f else 0.95f
                val cb = if (isRed) 0.12f else 0.96f
                val cw = 1.55f
                // Left curb
                curbs.addQuadNormal(
                    s0.x - s0.rx * (halfWidth + cw), s0.y + 0.10f, s0.z - s0.rz * (halfWidth + cw),
                    s0.x - s0.rx * halfWidth, s0.y + 0.06f, s0.z - s0.rz * halfWidth,
                    s1.x - s1.rx * halfWidth, s1.y + 0.06f, s1.z - s1.rz * halfWidth,
                    s1.x - s1.rx * (halfWidth + cw), s1.y + 0.10f, s1.z - s1.rz * (halfWidth + cw),
                    0f, 1f, 0f, cr, cg, cb
                )
                // Right curb
                curbs.addQuadNormal(
                    s0.x + s0.rx * halfWidth, s0.y + 0.06f, s0.z + s0.rz * halfWidth,
                    s0.x + s0.rx * (halfWidth + cw), s0.y + 0.10f, s0.z + s0.rz * (halfWidth + cw),
                    s1.x + s1.rx * (halfWidth + cw), s1.y + 0.10f, s1.z + s1.rz * (halfWidth + cw),
                    s1.x + s1.rx * halfWidth, s1.y + 0.06f, s1.z + s1.rz * halfWidth,
                    0f, 1f, 0f, cr, cg, cb
                )
            }

            // Trackside safety barrier walls (slightly outside curbs)
            val wallOff = halfWidth + 3.8f
            val wh = 1.15f
            val wallAlt = i % 2 == 0
            val (wr, wg, wb) = when (biome) {
                Biome.FOREST -> if (wallAlt) Triple(0.84f, 0.87f, 0.90f) else Triple(0.24f, 0.30f, 0.28f)
                Biome.DESERT -> if (wallAlt) Triple(0.95f, 0.56f, 0.16f) else Triple(0.22f, 0.20f, 0.22f)
                Biome.SNOW -> if (wallAlt) Triple(0.32f, 0.78f, 0.98f) else Triple(0.92f, 0.95f, 0.99f)
            }
            // Left wall inner face
            barriers.addQuad(
                s0.x - s0.rx * wallOff, s0.y, s0.z - s0.rz * wallOff,
                s1.x - s1.rx * wallOff, s1.y, s1.z - s1.rz * wallOff,
                s1.x - s1.rx * wallOff, s1.y + wh, s1.z - s1.rz * wallOff,
                s0.x - s0.rx * wallOff, s0.y + wh, s0.z - s0.rz * wallOff,
                wr, wg, wb
            )
            // Right wall inner face
            barriers.addQuad(
                s1.x + s1.rx * wallOff, s1.y, s1.z + s1.rz * wallOff,
                s0.x + s0.rx * wallOff, s0.y, s0.z + s0.rz * wallOff,
                s0.x + s0.rx * wallOff, s0.y + wh, s0.z + s0.rz * wallOff,
                s1.x + s1.rx * wallOff, s1.y + wh, s1.z + s1.rz * wallOff,
                wr, wg, wb
            )

            // Biome 3D Props every few segments
            if (i % 4 == 0) {
                val side = if (rng.nextBoolean()) 1f else -1f
                val dist = halfWidth + 11f + rng.nextFloat() * 18f
                val px = s0.x + s0.rx * side * dist
                val pz = s0.z + s0.rz * side * dist
                val py = s0.y - 0.5f
                when (biome) {
                    Biome.FOREST -> {
                        val h = 6.5f + rng.nextFloat() * 6f
                        props.addCylinderY(px, py, pz, 0.55f, 0.35f, 2.2f, 5, 0.36f, 0.22f, 0.12f, capTop = false)
                        props.addConeY(px, py + 1.8f, pz, 2.6f, h * 0.6f, 6, 0.10f, 0.44f, 0.20f)
                        props.addConeY(px, py + 1.8f + h * 0.35f, pz, 1.9f, h * 0.55f, 6, 0.14f, 0.54f, 0.26f)
                    }
                    Biome.DESERT -> {
                        if (i % 12 == 0) {
                            // Floodlight tower!
                            val lx = s0.x + s0.rx * side * (halfWidth + 5.2f)
                            val lz = s0.z + s0.rz * side * (halfWidth + 5.2f)
                            props.addCylinderY(lx, s0.y, lz, 0.22f, 0.14f, 11f, 5, 0.32f, 0.34f, 0.38f, capTop = false)
                            props.addBox(lx, s0.y + 11.2f, lz, 2.4f, 0.9f, 0.6f, 1.0f, 0.90f, 0.62f)
                        } else {
                            // Canyon rock mesa
                            val w = 5f + rng.nextFloat() * 8f
                            val h = 4f + rng.nextFloat() * 9f
                            props.addBox(px, py + h * 0.5f, pz, w, h, w * 0.8f, 0.72f, 0.38f, 0.20f)
                        }
                    }
                    Biome.SNOW -> {
                        if (rng.nextFloat() > 0.35f) {
                            // Frosted pine tree
                            val h = 6f + rng.nextFloat() * 5.5f
                            props.addCylinderY(px, py, pz, 0.5f, 0.3f, 2f, 5, 0.30f, 0.24f, 0.20f, capTop = false)
                            props.addConeY(px, py + 1.6f, pz, 2.5f, h * 0.55f, 6, 0.18f, 0.36f, 0.42f)
                            props.addConeY(px, py + 1.6f + h * 0.4f, pz, 1.8f, h * 0.45f, 6, 0.88f, 0.94f, 0.99f)
                        } else {
                            // Jagged alpine peak further out
                            val mx = s0.x + s0.rx * side * (dist + 28f)
                            val mz = s0.z + s0.rz * side * (dist + 28f)
                            val h = 24f + rng.nextFloat() * 24f
                            props.addConeY(mx, py - 2f, mz, 16f + rng.nextFloat() * 10f, h, 5, 0.54f, 0.64f, 0.76f)
                            props.addConeY(mx, py + h * 0.52f, mz, 7.5f, h * 0.50f, 5, 0.94f, 0.97f, 1.0f)
                        }
                    }
                }
            }

            // Overhead bridge arches at checkpoints in Forest & Snow
            if ((i == 45 || i == 90 || i == 135) && biome != Biome.DESERT) {
                val br = if (biome == Biome.FOREST) Triple(0.24f, 0.28f, 0.33f) else Triple(0.20f, 0.45f, 0.68f)
                val lx = s0.x - s0.rx * (halfWidth + 4.2f)
                val lz = s0.z - s0.rz * (halfWidth + 4.2f)
                val rx = s0.x + s0.rx * (halfWidth + 4.2f)
                val rz = s0.z + s0.rz * (halfWidth + 4.2f)
                props.addBox(lx, s0.y + 4.8f, lz, 1.6f, 9.6f, 1.8f, br.first, br.second, br.third)
                props.addBox(rx, s0.y + 4.8f, rz, 1.6f, 9.6f, 1.8f, br.first, br.second, br.third)
                // Cross span quad bar
                val spanY = s0.y + 8.6f
                props.addQuad(lx, spanY, lz, rx, spanY, rz, rx, spanY + 1.4f, rz, lx, spanY + 1.4f, lz, 0.95f, 0.18f, 0.14f)
            }
        }

        // Huge biome ground plane
        val ground = MeshBuilder()
        val (gr, gg, gb) = when (biome) {
            Biome.FOREST -> Triple(0.14f, 0.36f, 0.16f)
            Biome.DESERT -> Triple(0.76f, 0.49f, 0.26f)
            Biome.SNOW -> Triple(0.84f, 0.90f, 0.96f)
        }
        val extent = 520f
        ground.addQuadNormal(-extent, -5.5f, extent, extent, -5.5f, extent, extent, -5.5f, -extent, -extent, -5.5f, -extent, 0f, 1f, 0f, gr, gg, gb)

        // Start/Finish Gantry + 5 Red Lights-Out orb positions
        val sStart = samples[0]
        val gantry = MeshBuilder()
        val gxL = sStart.x - sStart.rx * (halfWidth + 3.2f)
        val gzL = sStart.z - sStart.rz * (halfWidth + 3.2f)
        val gxR = sStart.x + sStart.rx * (halfWidth + 3.2f)
        val gzR = sStart.z + sStart.rz * (halfWidth + 3.2f)
        gantry.addBox(gxL, sStart.y + 4.5f, gzL, 1.1f, 9.0f, 1.1f, 0.12f, 0.14f, 0.18f)
        gantry.addBox(gxR, sStart.y + 4.5f, gzR, 1.1f, 9.0f, 1.1f, 0.12f, 0.14f, 0.18f)
        val gy = sStart.y + 7.6f
        gantry.addQuad(gxL, gy, gzL, gxR, gy, gzR, gxR, gy + 1.4f, gzR, gxL, gy + 1.4f, gzL, 0.09f, 0.11f, 0.15f)
        gantry.addQuad(gxR, gy, gzR, gxL, gy, gzL, gxL, gy + 1.4f, gzL, gxR, gy + 1.4f, gzR, 0.09f, 0.11f, 0.15f)
        // Racing scarlet stripe along gantry
        gantry.addQuad(gxL, gy + 1.15f, gzL, gxR, gy + 1.15f, gzR, gxR, gy + 1.4f, gzR, gxL, gy + 1.4f, gzL, 1f, 0.17f, 0.12f)

        val orbs = ArrayList<Triple<Float, Float, Float>>(5)
        for (k in 0 until 5) {
            val f = (k - 2) * 1.9f
            orbs.add(Triple(sStart.x + sStart.rx * f, gy + 0.55f, sStart.z + sStart.rz * f))
        }

        val atmosphere = when (biome) {
            Biome.FOREST -> BiomeAtmosphere(
                skyTopR = 0.24f, skyTopG = 0.56f, skyTopB = 0.86f,
                fogR = 0.62f, fogG = 0.78f, fogB = 0.90f,
                lightDirX = 0.45f, lightDirY = 0.82f, lightDirZ = 0.35f,
                lightR = 1.0f, lightG = 0.96f, lightB = 0.88f,
                ambR = 0.42f, ambG = 0.46f, ambB = 0.48f,
                particleColor = 0xFF66BB44
            )
            Biome.DESERT -> BiomeAtmosphere(
                skyTopR = 0.18f, skyTopG = 0.16f, skyTopB = 0.34f,
                fogR = 0.86f, fogG = 0.48f, fogB = 0.28f,
                lightDirX = -0.60f, lightDirY = 0.48f, lightDirZ = 0.64f,
                lightR = 1.0f, lightG = 0.76f, lightB = 0.46f,
                ambR = 0.38f, ambG = 0.28f, ambB = 0.28f,
                particleColor = 0xFFFFB766
            )
            Biome.SNOW -> BiomeAtmosphere(
                skyTopR = 0.36f, skyTopG = 0.62f, skyTopB = 0.86f,
                fogR = 0.78f, fogG = 0.88f, fogB = 0.96f,
                lightDirX = 0.30f, lightDirY = 0.85f, lightDirZ = -0.42f,
                lightR = 0.94f, lightG = 0.97f, lightB = 1.0f,
                ambR = 0.48f, ambG = 0.54f, ambB = 0.64f,
                particleColor = 0xFFFFFFFF
            )
        }

        // Normalize track polyline for HUD mini-map radar
        var minX = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE
        var minZ = Float.MAX_VALUE; var maxZ = -Float.MAX_VALUE
        for (s in samples) {
            if (s.x < minX) minX = s.x
            if (s.x > maxX) maxX = s.x
            if (s.z < minZ) minZ = s.z
            if (s.z > maxZ) maxZ = s.z
        }
        val span = maxOf(maxX - minX, maxZ - minZ).coerceAtLeast(1f)
        val padX = (span - (maxX - minX)) * 0.5f
        val padZ = (span - (maxZ - minZ)) * 0.5f
        val miniMap = samples.filterIndexed { idx, _ -> idx % 3 == 0 }.map { s ->
            Pair((s.x - minX + padX) / span, (s.z - minZ + padZ) / span)
        }

        val checkpoints = intArrayOf(
            numPoints / 4,
            numPoints / 2,
            (numPoints * 3) / 4,
            0
        )

        return CircuitData(
            levelNumber = levelNumber,
            biome = biome,
            samples = samples,
            halfWidth = halfWidth,
            asphaltMesh = asphalt.build(),
            curbMesh = curbs.build(),
            barrierMesh = barriers.build(),
            groundMesh = ground.build(),
            propsMesh = props.build(),
            gantryMesh = gantry.build(),
            lightOrbPositions = orbs,
            atmosphere = atmosphere,
            checkpointIndices = checkpoints,
            miniMapNormalized = miniMap
        )
    }
}
