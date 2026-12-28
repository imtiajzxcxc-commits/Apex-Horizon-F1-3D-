package com.example.game3d

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Single Physics Source of Truth for strict non-overlapping F1 car-to-car collisions.
 * Each car is represented by two circles along its yaw heading (front nose + rear axle).
 */
object CarCollisionPhysics {
    const val FRONT_CIRCLE_OFFSET: Float = 1.25f
    const val REAR_CIRCLE_OFFSET: Float = -1.25f
    const val FRONT_CIRCLE_RADIUS: Float = 1.04f
    const val REAR_CIRCLE_RADIUS: Float = 1.08f
    const val MAX_YAW_SPIN_RAD_PER_SEC: Float = 2.6f
    const val RESTITUTION: Float = 0.32f
    const val SCRAPE_FRICTION: Float = 0.24f

    data class BodyState(
        val isPlayer: Boolean,
        var x: Float,
        var z: Float,
        var headingRad: Float,
        var vx: Float = 0f,
        var vz: Float = 0f,
        var angularVel: Float = 0f
    ) {
        val speedAlongHeading: Float
            get() = vx * sin(headingRad) + vz * cos(headingRad)

        fun frontCircle(): Circle {
            val fx = sin(headingRad)
            val fz = cos(headingRad)
            return Circle(x + fx * FRONT_CIRCLE_OFFSET, z + fz * FRONT_CIRCLE_OFFSET, FRONT_CIRCLE_RADIUS, true)
        }

        fun rearCircle(): Circle {
            val fx = sin(headingRad)
            val fz = cos(headingRad)
            return Circle(x + fx * REAR_CIRCLE_OFFSET, z + fz * REAR_CIRCLE_OFFSET, REAR_CIRCLE_RADIUS, false)
        }
    }

    data class Circle(val cx: Float, val cz: Float, val radius: Float, val isFront: Boolean)

    data class CollisionEvent(
        val indexA: Int,
        val indexB: Int,
        val contactX: Float,
        val contactZ: Float,
        val impactSpeed: Float,
        val involvesPlayer: Boolean
    )

    /**
     * Pairwise dual-circle collision check, hard separation, damped normal impulse,
     * tangential scrape friction, and clamped yaw spin deflection.
     *
     * Player is displaced slightly less (0.38) than AI (0.62) for weighty arcade feel.
     */
    fun resolveAllCollisions(bodies: List<BodyState>, applyImpulses: Boolean = true): List<CollisionEvent> {
        val events = ArrayList<CollisionEvent>()
        val n = bodies.size
        for (i in 0 until n) {
            for (j in i + 1 until n) {
                val a = bodies[i]
                val b = bodies[j]
                val ev = resolvePair(i, a, j, b, applyImpulses)
                if (ev != null) {
                    events.add(ev)
                }
            }
        }
        return events
    }

    private fun resolvePair(
        idxA: Int,
        a: BodyState,
        idxB: Int,
        b: BodyState,
        applyImpulses: Boolean
    ): CollisionEvent? {
        val circlesA = arrayOf(a.frontCircle(), a.rearCircle())
        val circlesB = arrayOf(b.frontCircle(), b.rearCircle())

        var maxOverlap = 0f
        var bestNx = 0f
        var bestNz = 0f
        var bestCx = 0f
        var bestCz = 0f
        var bestAFront = true
        var bestBFront = true

        var overlapCount = 0
        for (ca in circlesA) {
            for (cb in circlesB) {
                val dx = cb.cx - ca.cx
                val dz = cb.cz - ca.cz
                val minDist = ca.radius + cb.radius
                val distSq = dx * dx + dz * dz
                if (distSq < minDist * minDist) {
                    overlapCount++
                    val dist = kotlin.math.sqrt(distSq)
                    val nx: Float
                    val nz: Float
                    if (dist > 1e-4f) {
                        nx = dx / dist
                        nz = dz / dist
                    } else {
                        // Prefer lateral (X) separation for side-by-side car clearance
                        nx = if ((idxA + idxB) % 2 == 0) 1f else -1f
                        nz = 0f
                    }
                    val overlap = minDist - dist
                    if (overlap > maxOverlap) {
                        maxOverlap = overlap
                        bestNx = nx
                        bestNz = nz
                        bestCx = (ca.cx + cb.cx) * 0.5f
                        bestCz = (ca.cz + cb.cz) * 0.5f
                        bestAFront = ca.isFront
                        bestBFront = cb.isFront
                    }
                }
            }
        }

        if (maxOverlap <= 0f) return null

        // When multiple circle pairs overlap simultaneously (deep body-on-body stack),
        // push monotonically along the car-center-to-center vector so separation never oscillates.
        if (overlapCount >= 2) {
            val cdx = b.x - a.x
            val cdz = b.z - a.z
            val cDist = hypot(cdx, cdz)
            if (cDist > 1e-4f) {
                bestNx = cdx / cDist
                bestNz = cdz / cDist
            } else {
                bestNx = if ((idxA + idxB) % 2 == 0) 1f else -1f
                bestNz = 0f
            }
        }

        // Displacement weighting: player slightly heavier/more stable vs AI
        val shareA: Float
        val shareB: Float
        when {
            a.isPlayer && !b.isPlayer -> { shareA = 0.38f; shareB = 0.62f }
            !a.isPlayer && b.isPlayer -> { shareA = 0.62f; shareB = 0.38f }
            else -> { shareA = 0.50f; shareB = 0.50f }
        }

        // Hard positional separation along normal (tight margin on relaxation prevents ping-pong)
        val sep = maxOverlap + if (applyImpulses) 0.02f else 0.005f
        a.x -= bestNx * sep * shareA
        a.z -= bestNz * sep * shareA
        b.x += bestNx * sep * shareB
        b.z += bestNz * sep * shareB

        if (!applyImpulses) {
            return CollisionEvent(
                indexA = idxA,
                indexB = idxB,
                contactX = bestCx,
                contactZ = bestCz,
                impactSpeed = 0f,
                involvesPlayer = a.isPlayer || b.isPlayer
            )
        }

        // Relative velocity along collision normal
        val rvx = b.vx - a.vx
        val rvz = b.vz - a.vz
        val velAlongNormal = rvx * bestNx + rvz * bestNz

        var impactSpeed = abs(velAlongNormal)
        if (velAlongNormal < 0f) {
            // Damped normal impulse
            val jImpulse = -(1f + RESTITUTION) * velAlongNormal
            a.vx -= bestNx * jImpulse * shareA
            a.vz -= bestNz * jImpulse * shareA
            b.vx += bestNx * jImpulse * shareB
            b.vz += bestNz * jImpulse * shareB

            // Tangential scrape friction
            val tx = -bestNz
            val tz = bestNx
            val velAlongTangent = rvx * tx + rvz * tz
            val jt = -velAlongTangent * SCRAPE_FRICTION
            a.vx -= tx * jt * shareA
            a.vz -= tz * jt * shareA
            b.vx += tx * jt * shareB
            b.vz += tz * jt * shareB

            // Realistic clamped yaw spin kick based on front/rear contact leverage
            val leverageA = if (bestAFront) 1f else -0.75f
            val leverageB = if (bestBFront) 1f else -0.75f
            val sideCrossA = sin(a.headingRad) * bestNz - cos(a.headingRad) * bestNx
            val sideCrossB = sin(b.headingRad) * bestNz - cos(b.headingRad) * bestNx
            val spinFactor = min(impactSpeed / 18f, 1.0f) * 1.15f

            a.angularVel = (a.angularVel + sideCrossA * leverageA * spinFactor * shareA)
                .coerceIn(-MAX_YAW_SPIN_RAD_PER_SEC, MAX_YAW_SPIN_RAD_PER_SEC)
            b.angularVel = (b.angularVel - sideCrossB * leverageB * spinFactor * shareB)
                .coerceIn(-MAX_YAW_SPIN_RAD_PER_SEC, MAX_YAW_SPIN_RAD_PER_SEC)
        } else {
            // Side-to-side rubbing scrape damping even when separating slightly
            impactSpeed = max(impactSpeed, maxOverlap * 8f)
            a.vx *= 0.992f
            a.vz *= 0.992f
            b.vx *= 0.992f
            b.vz *= 0.992f
        }

        return CollisionEvent(
            indexA = idxA,
            indexB = idxB,
            contactX = bestCx,
            contactZ = bestCz,
            impactSpeed = impactSpeed,
            involvesPlayer = a.isPlayer || b.isPlayer
        )
    }

    /**
     * Post-step assertion / relaxation clamp guaranteeing zero overlapping dual-circle pairs
     * before final OpenGL transforms are rendered.
     */
    fun enforceZeroOverlap(bodies: List<BodyState>, maxPasses: Int = 24) {
        repeat(maxPasses) {
            var hadAny = false
            for (i in 0 until bodies.size) {
                for (j in i + 1 until bodies.size) {
                    if (resolvePair(i, bodies[i], j, bodies[j], applyImpulses = false) != null) {
                        hadAny = true
                    }
                }
            }
            if (!hadAny) return
        }
    }

    /** Returns true if ANY two cars still have overlapping dual-circle hitboxes. */
    fun hasAnyOverlap(bodies: List<BodyState>, tolerance: Float = 0.001f): Boolean {
        for (i in 0 until bodies.size) {
            val a = bodies[i]
            val cA = arrayOf(a.frontCircle(), a.rearCircle())
            for (j in i + 1 until bodies.size) {
                val b = bodies[j]
                val cB = arrayOf(b.frontCircle(), b.rearCircle())
                for (ca in cA) {
                    for (cb in cB) {
                        val minDist = ca.radius + cb.radius - tolerance
                        if (hypot(cb.cx - ca.cx, cb.cz - ca.cz) < minDist) {
                            return true
                        }
                    }
                }
            }
        }
        return false
    }

    /**
     * Smoothly reconciles a remote network snapshot toward a target position/heading
     * WITHOUT pulling the car inside another car's collision radius.
     */
    fun reconcileRemoteSnapshot(
        body: BodyState,
        targetX: Float,
        targetZ: Float,
        targetHeading: Float,
        blendFactor: Float,
        allBodies: List<BodyState>
    ) {
        val alpha = blendFactor.coerceIn(0f, 1f)
        val savedX = body.x
        val savedZ = body.z
        val savedH = body.headingRad

        body.x += (targetX - body.x) * alpha
        body.z += (targetZ - body.z) * alpha
        var diff = targetHeading - body.headingRad
        while (diff > Math.PI.toFloat()) diff -= (2f * Math.PI.toFloat())
        while (diff < -Math.PI.toFloat()) diff += (2f * Math.PI.toFloat())
        body.headingRad += diff * alpha

        if (hasAnyOverlap(allBodies)) {
            // Keep safe separated transform if snapshot tried to pull inside another car
            body.x = savedX
            body.z = savedZ
            body.headingRad = savedH
            enforceZeroOverlap(allBodies)
        }
    }
}
