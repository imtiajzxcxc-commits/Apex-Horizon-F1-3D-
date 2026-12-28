package com.example

import com.example.game3d.CarCollisionPhysics
import com.example.game3d.CarCollisionPhysics.BodyState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class CollisionPhysicsTest {

    @Test
    fun noseToTailOverlapSeparatesAndBounces() {
        val player = BodyState(isPlayer = true, x = 0f, z = 0f, headingRad = 0f, vx = 0f, vz = 25f)
        val ai = BodyState(isPlayer = false, x = 0f, z = 3.2f, headingRad = 0f, vx = 0f, vz = 5f)
        val bodies = listOf(player, ai)

        assertTrue(CarCollisionPhysics.hasAnyOverlap(bodies))
        val events = CarCollisionPhysics.resolveAllCollisions(bodies, applyImpulses = true)
        CarCollisionPhysics.enforceZeroOverlap(bodies)

        assertEquals(1, events.size)
        assertTrue(events.first().involvesPlayer)
        assertFalse(CarCollisionPhysics.hasAnyOverlap(bodies))
        // Player pushed backward less than AI pushed forward
        assertTrue(player.z < 0f)
        assertTrue(ai.z > 3.2f)
        assertTrue(abs(player.z) < abs(ai.z - 3.2f))
        // Impulse slows faster rear car and speeds up front car
        assertTrue(player.vz < 25f)
        assertTrue(ai.vz > 5f)
    }

    @Test
    fun zeroDistanceSpawnResolvesDeterministicallyWithoutNaN() {
        val a = BodyState(isPlayer = true, x = 5f, z = 5f, headingRad = 0f)
        val b = BodyState(isPlayer = false, x = 5f, z = 5f, headingRad = 0f)
        val bodies = listOf(a, b)

        CarCollisionPhysics.resolveAllCollisions(bodies)
        CarCollisionPhysics.enforceZeroOverlap(bodies)

        assertFalse(a.x.isNaN() || a.z.isNaN() || b.x.isNaN() || b.z.isNaN())
        assertFalse(CarCollisionPhysics.hasAnyOverlap(bodies))
    }

    @Test
    fun yawSpinRemainsClampedOnHighSpeedImpact() {
        val a = BodyState(isPlayer = true, x = 0f, z = 0f, headingRad = 0f, vx = 30f, vz = 0f)
        val b = BodyState(isPlayer = false, x = 1.1f, z = 1.2f, headingRad = 0.3f, vx = -30f, vz = 0f)
        val bodies = listOf(a, b)

        CarCollisionPhysics.resolveAllCollisions(bodies)
        assertTrue(abs(a.angularVel) <= CarCollisionPhysics.MAX_YAW_SPIN_RAD_PER_SEC)
        assertTrue(abs(b.angularVel) <= CarCollisionPhysics.MAX_YAW_SPIN_RAD_PER_SEC)
    }

    @Test
    fun remoteSnapshotReconciliationRejectsPullingInsideAnotherCar() {
        val player = BodyState(isPlayer = true, x = 0f, z = 0f, headingRad = 0f)
        val remote = BodyState(isPlayer = false, x = 4.2f, z = 0f, headingRad = 0f)
        val bodies = listOf(player, remote)

        assertFalse(CarCollisionPhysics.hasAnyOverlap(bodies))
        // Malicious or stale network packet tries to place remote car directly on player
        CarCollisionPhysics.reconcileRemoteSnapshot(
            body = remote,
            targetX = 0.2f,
            targetZ = 0f,
            targetHeading = 0f,
            blendFactor = 0.9f,
            allBodies = bodies
        )
        assertFalse(CarCollisionPhysics.hasAnyOverlap(bodies))
    }

    @Test
    fun fourCarPileupEnforcesZeroOverlap() {
        val bodies = listOf(
            BodyState(isPlayer = true, x = 0f, z = 0f, headingRad = 0f, vx = 0f, vz = 20f),
            BodyState(isPlayer = false, x = 0.5f, z = 1.0f, headingRad = 0.1f, vx = -2f, vz = 8f),
            BodyState(isPlayer = false, x = -0.6f, z = 1.5f, headingRad = -0.1f, vx = 2f, vz = 6f),
            BodyState(isPlayer = false, x = 0.1f, z = 2.2f, headingRad = 0f, vx = 0f, vz = 2f)
        )
        CarCollisionPhysics.resolveAllCollisions(bodies)
        CarCollisionPhysics.enforceZeroOverlap(bodies, maxPasses = 30)
        val diag = bodies.mapIndexed { idx, b -> "c$idx=(%.2f,%.2f)".format(b.x, b.z) }.joinToString(" ")
        assertFalse("Remaining overlap: $diag", CarCollisionPhysics.hasAnyOverlap(bodies))
    }
}
