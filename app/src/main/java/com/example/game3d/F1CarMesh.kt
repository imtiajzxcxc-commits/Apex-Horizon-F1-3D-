package com.example.game3d

import android.opengl.Matrix
import com.example.model.CarConfig

/**
 * Detailed parametric 3D Formula 1 car built once and shared across player & AI cars
 * with live per-car tinting, steering front wheels, spinning tires, DRS flap animation,
 * glowing brake light, exhaust flame, and soft contact shadow.
 */
class F1CarMesh {
    val bodyMesh: MeshBuffer
    val accentMesh: MeshBuffer
    val wingMesh: MeshBuffer
    val drsFlapMesh: MeshBuffer
    val carbonMesh: MeshBuffer
    val helmetMesh: MeshBuffer
    val wheelTireFront: MeshBuffer
    val wheelTireRear: MeshBuffer
    val wheelRimFront: MeshBuffer
    val wheelRimRear: MeshBuffer
    val sidewallFront: MeshBuffer
    val sidewallRear: MeshBuffer
    val brakeLightMesh: MeshBuffer
    val exhaustFlameMesh: MeshBuffer
    val shadowQuad: MeshBuffer

    private val partMatrix = FloatArray(16)
    private val tempMatrix = FloatArray(16)

    init {
        // Forward is +Z, Up is +Y, Right is +X. Car length ~4.8 units, width ~2.05 units.
        bodyMesh = MeshBuilder().apply {
            // Main monocoque tub
            addTaperedZ(0f, 0.24f, 0.72f, 0.66f, -0.8f, 1.05f, 0.68f, 0.56f, 1f, 1f, 1f)
            // Tapered F1 nose cone
            addTaperedZ(0f, 0.25f, 0.65f, 0.34f, 1.05f, 2.38f, 0.54f, 0.20f, 1f, 1f, 1f)
            // Nose tip bulge
            addBox(0f, 0.28f, 2.34f, 0.22f, 0.11f, 0.22f, 1f, 1f, 1f)
            // Sculpted sidepods (left & right)
            addTaperedZ(-0.62f, 0.22f, 0.60f, 0.64f, -1.25f, 0.68f, 0.56f, 0.64f, 1f, 1f, 1f)
            addTaperedZ(0.62f, 0.22f, 0.60f, 0.64f, -1.25f, 0.68f, 0.56f, 0.64f, 1f, 1f, 1f)
            // Sidepod intake undercut shoulders
            addBox(-0.64f, 0.54f, 0.70f, 0.54f, 0.18f, 0.24f, 1f, 1f, 1f)
            addBox(0.64f, 0.54f, 0.70f, 0.54f, 0.18f, 0.24f, 1f, 1f, 1f)
            // Rear engine cover taper
            addTaperedZ(0f, 0.28f, 0.60f, 0.96f, -1.85f, -0.20f, 0.34f, 0.72f, 1f, 1f, 1f)
            // Overhead roll-hoop airbox intake
            addTaperedZ(0f, 0.72f, 0.98f, 1.06f, -0.82f, -0.10f, 0.30f, 0.42f, 1f, 1f, 1f)
        }.build()

        accentMesh = MeshBuilder().apply {
            // Shark fin dorsal spine
            addBox(0f, 0.86f, -1.10f, 0.05f, 0.42f, 1.25f, 1f, 1f, 1f)
            // Nose racing stripe
            addTaperedZ(0f, 0.63f, 0.68f, 0.37f, 1.05f, 2.30f, 0.18f, 0.08f, 1f, 1f, 1f)
            // Sidepod flash stripes
            addBox(-0.91f, 0.44f, -0.15f, 0.05f, 0.13f, 1.35f, 1f, 1f, 1f)
            addBox(0.91f, 0.44f, -0.15f, 0.05f, 0.13f, 1.35f, 1f, 1f, 1f)
            // T-cam camera pod above airbox
            addBox(0f, 1.12f, -0.22f, 0.44f, 0.06f, 0.10f, 1f, 1f, 1f)
            addBox(0f, 1.06f, -0.22f, 0.10f, 0.12f, 0.09f, 1f, 1f, 1f)
            // Wing mirror stalks + pods
            addBox(-0.56f, 0.68f, 0.74f, 0.22f, 0.06f, 0.10f, 1f, 1f, 1f)
            addBox(0.56f, 0.68f, 0.74f, 0.22f, 0.06f, 0.10f, 1f, 1f, 1f)
        }.build()

        wingMesh = MeshBuilder().apply {
            // Front wing main plane (swept wide)
            addBox(0f, 0.16f, 2.26f, 2.02f, 0.055f, 0.42f, 1f, 1f, 1f)
            // Front wing upper cascade flaps
            addBox(-0.62f, 0.24f, 2.15f, 0.76f, 0.045f, 0.24f, 1f, 1f, 1f)
            addBox(0.62f, 0.24f, 2.15f, 0.76f, 0.045f, 0.24f, 1f, 1f, 1f)
            // Front wing endplates
            addBox(-1.02f, 0.29f, 2.22f, 0.055f, 0.30f, 0.56f, 1f, 1f, 1f)
            addBox(1.02f, 0.29f, 2.22f, 0.055f, 0.30f, 0.56f, 1f, 1f, 1f)
            // Rear wing lower main plane
            addBox(0f, 0.88f, -2.06f, 1.48f, 0.06f, 0.36f, 1f, 1f, 1f)
            // Rear wing endplates
            addBox(-0.76f, 0.88f, -2.04f, 0.06f, 0.60f, 0.54f, 1f, 1f, 1f)
            addBox(0.76f, 0.88f, -2.04f, 0.06f, 0.60f, 0.54f, 1f, 1f, 1f)
            // Rear wing lower beam wing
            addBox(0f, 0.52f, -1.98f, 1.18f, 0.05f, 0.20f, 1f, 1f, 1f)
        }.build()

        // Hinged upper DRS flap centered around local (0, 0, 0) so we can pitch it open!
        drsFlapMesh = MeshBuilder().apply {
            addBox(0f, 0.0f, -0.06f, 1.46f, 0.055f, 0.24f, 1f, 1f, 1f)
        }.build()

        carbonMesh = MeshBuilder().apply {
            // Wide aerodynamic floor & splitter
            addBox(0f, 0.14f, -0.25f, 1.88f, 0.06f, 3.05f, 0.11f, 0.12f, 0.15f)
            // Rear diffuser ramp
            addBox(0f, 0.20f, -1.80f, 1.18f, 0.16f, 0.42f, 0.10f, 0.11f, 0.14f)
            // Front wing pillars
            addBox(-0.14f, 0.22f, 2.22f, 0.05f, 0.14f, 0.22f, 0.13f, 0.14f, 0.17f)
            addBox(0.14f, 0.22f, 2.22f, 0.05f, 0.14f, 0.22f, 0.13f, 0.14f, 0.17f)
            // Rear wing swan-neck pillar
            addBox(0f, 0.66f, -1.94f, 0.08f, 0.54f, 0.26f, 0.13f, 0.14f, 0.17f)
            // Sidepod dark radiator intakes
            addBox(-0.62f, 0.44f, 0.78f, 0.44f, 0.22f, 0.08f, 0.05f, 0.05f, 0.07f)
            addBox(0.62f, 0.44f, 0.78f, 0.44f, 0.22f, 0.08f, 0.05f, 0.05f, 0.07f)
            // Dark airbox hole
            addBox(0f, 0.88f, -0.07f, 0.22f, 0.16f, 0.08f, 0.04f, 0.04f, 0.06f)
            // Titanium Halo safety hoop
            addBox(0f, 0.78f, 0.60f, 0.065f, 0.22f, 0.065f, 0.22f, 0.24f, 0.28f)
            addBox(-0.22f, 0.86f, 0.34f, 0.06f, 0.06f, 0.62f, 0.22f, 0.24f, 0.28f)
            addBox(0.22f, 0.86f, 0.34f, 0.06f, 0.06f, 0.62f, 0.22f, 0.24f, 0.28f)
            addBox(0f, 0.86f, 0.61f, 0.46f, 0.06f, 0.08f, 0.22f, 0.24f, 0.28f)
            // Suspension wishbones (front & rear)
            addBox(-0.54f, 0.34f, 1.48f, 0.82f, 0.055f, 0.16f, 0.16f, 0.17f, 0.20f)
            addBox(0.54f, 0.34f, 1.48f, 0.82f, 0.055f, 0.16f, 0.16f, 0.17f, 0.20f)
            addBox(-0.56f, 0.36f, -1.52f, 0.84f, 0.06f, 0.18f, 0.16f, 0.17f, 0.20f)
            addBox(0.56f, 0.36f, -1.52f, 0.84f, 0.06f, 0.18f, 0.16f, 0.17f, 0.20f)
            // Exhaust tailpipe
            addBox(0f, 0.40f, -1.96f, 0.16f, 0.16f, 0.24f, 0.26f, 0.26f, 0.29f)
        }.build()

        helmetMesh = MeshBuilder().apply {
            // Driver helmet crown
            addCylinderY(0f, 0.64f, 0.12f, 0.16f, 0.14f, 0.20f, 10, 0.96f, 0.97f, 0.99f)
            // Reflective visor band
            addBox(0f, 0.75f, 0.23f, 0.24f, 0.085f, 0.10f, 0.02f, 0.85f, 0.95f)
        }.build()

        wheelTireFront = MeshBuilder().apply {
            addCylinderX(0f, 0f, 0f, 0.34f, 0.33f, 14, 0.09f, 0.095f, 0.11f)
        }.build()
        wheelTireRear = MeshBuilder().apply {
            addCylinderX(0f, 0f, 0f, 0.37f, 0.44f, 14, 0.09f, 0.095f, 0.11f)
        }.build()
        wheelRimFront = MeshBuilder().apply {
            addCylinderX(0f, 0f, 0f, 0.19f, 0.345f, 10, 1f, 1f, 1f)
        }.build()
        wheelRimRear = MeshBuilder().apply {
            addCylinderX(0f, 0f, 0f, 0.21f, 0.455f, 10, 1f, 1f, 1f)
        }.build()
        sidewallFront = MeshBuilder().apply {
            addRingX(0.172f, 0f, 0f, 0.23f, 0.275f, 14, 1f, 1f, 1f, 1f)
            addRingX(-0.172f, 0f, 0f, 0.23f, 0.275f, 14, -1f, 1f, 1f, 1f)
        }.build()
        sidewallRear = MeshBuilder().apply {
            addRingX(0.228f, 0f, 0f, 0.25f, 0.30f, 14, 1f, 1f, 1f, 1f)
            addRingX(-0.228f, 0f, 0f, 0.25f, 0.30f, 14, -1f, 1f, 1f, 1f)
        }.build()

        brakeLightMesh = MeshBuilder().apply {
            addBox(0f, 0.35f, -2.06f, 0.14f, 0.18f, 0.06f, 1f, 0.10f, 0.08f)
            // Rear wing endplate LED brake strips
            addBox(-0.76f, 0.88f, -2.31f, 0.045f, 0.46f, 0.05f, 1f, 0.10f, 0.08f)
            addBox(0.76f, 0.88f, -2.31f, 0.045f, 0.46f, 0.05f, 1f, 0.10f, 0.08f)
        }.build()

        exhaustFlameMesh = MeshBuilder().apply {
            addConeNegZ(0f, 0f, 0f, 0.12f, 1.35f, 8, 1f, 1f, 1f, 0.90f)
        }.build()

        shadowQuad = MeshBuilder().apply {
            addQuadNormal(
                -1.35f, 0.03f, 2.55f,
                1.35f, 0.03f, 2.55f,
                1.35f, 0.03f, -2.55f,
                -1.35f, 0.03f, -2.55f,
                0f, 1f, 0f,
                0.0f, 0.0f, 0.0f, 0.48f
            )
        }.build()
    }

    fun drawCar(
        shader: LitShader,
        vpMatrix: FloatArray,
        carMatrix: FloatArray,
        config: CarConfig,
        steerAngleDeg: Float,
        wheelSpinDeg: Float,
        drsOpenFraction: Float, // 0..1
        isBraking: Boolean,
        flameIntensity: Float,  // 0..1
        drawShadow: Boolean
    ) {
        val bodyShininess = config.finishStyle.shininess
        val bodySpec = if (config.finishStyle.metallicMix > 0.4f) 0.82f else 0.22f

        if (drawShadow) {
            shader.draw(shadowQuad, vpMatrix, carMatrix, shininess = 1f, specular = 0f, alphaOverride = 0.50f)
        }

        shader.draw(carbonMesh, vpMatrix, carMatrix, shininess = 16f, specular = 0.22f)
        shader.draw(bodyMesh, vpMatrix, carMatrix, tintArgb = config.bodyColor, shininess = bodyShininess, specular = bodySpec)
        shader.draw(accentMesh, vpMatrix, carMatrix, tintArgb = config.accentColor, shininess = bodyShininess, specular = bodySpec)
        shader.draw(wingMesh, vpMatrix, carMatrix, tintArgb = config.wingColor, shininess = 40f, specular = 0.55f)
        shader.draw(helmetMesh, vpMatrix, carMatrix, shininess = 80f, specular = 0.9f)

        // Rear DRS flap animation (pivots upward when open!)
        Matrix.setIdentityM(tempMatrix, 0)
        Matrix.translateM(tempMatrix, 0, 0f, 1.07f, -2.02f)
        Matrix.rotateM(tempMatrix, 0, -drsOpenFraction * 36f, 1f, 0f, 0f)
        Matrix.multiplyMM(partMatrix, 0, carMatrix, 0, tempMatrix, 0)
        shader.draw(drsFlapMesh, vpMatrix, partMatrix, tintArgb = config.accentColor, shininess = 48f, specular = 0.6f)

        // Brake rain light (pulses fierce crimson when braking)
        val brakeEmissive = if (isBraking) 2.2f else 0.25f
        shader.draw(brakeLightMesh, vpMatrix, carMatrix, tintArgb = if (isBraking) 0xFFFF2010 else 0xFF700808, emissive = brakeEmissive)

        // Wheels (FL, FR, RL, RR)
        val sidewallCol = config.tireCompound.sidewallColor
        drawWheel(shader, vpMatrix, carMatrix, -0.94f, 0.34f, 1.48f, steerAngleDeg, wheelSpinDeg, true, config.rimColor, sidewallCol)
        drawWheel(shader, vpMatrix, carMatrix, 0.94f, 0.34f, 1.48f, steerAngleDeg, wheelSpinDeg, true, config.rimColor, sidewallCol)
        drawWheel(shader, vpMatrix, carMatrix, -0.96f, 0.37f, -1.52f, 0f, wheelSpinDeg, false, config.rimColor, sidewallCol)
        drawWheel(shader, vpMatrix, carMatrix, 0.96f, 0.37f, -1.52f, 0f, wheelSpinDeg, false, config.rimColor, sidewallCol)

        // Exhaust / DRS flame cone
        if (flameIntensity > 0.05f) {
            Matrix.setIdentityM(tempMatrix, 0)
            Matrix.translateM(tempMatrix, 0, 0f, 0.40f, -2.05f)
            val sXY = 0.7f + flameIntensity * 0.6f
            val sZ = 0.4f + flameIntensity * 1.4f
            Matrix.scaleM(tempMatrix, 0, sXY, sXY, sZ)
            Matrix.multiplyMM(partMatrix, 0, carMatrix, 0, tempMatrix, 0)
            val flameCol = if (drsOpenFraction > 0.2f) config.trailStyle.colorHex else 0xFFFF8800
            shader.draw(exhaustFlameMesh, vpMatrix, partMatrix, tintArgb = flameCol, emissive = 1.8f, specular = 0f, alphaOverride = 0.85f)
        }
    }

    private fun drawWheel(
        shader: LitShader,
        vpMatrix: FloatArray,
        carMatrix: FloatArray,
        x: Float, y: Float, z: Float,
        steerDeg: Float, spinDeg: Float,
        isFront: Boolean,
        rimColor: Long,
        sidewallColor: Long
    ) {
        Matrix.setIdentityM(tempMatrix, 0)
        Matrix.translateM(tempMatrix, 0, x, y, z)
        if (steerDeg != 0f) Matrix.rotateM(tempMatrix, 0, steerDeg, 0f, 1f, 0f)
        Matrix.rotateM(tempMatrix, 0, spinDeg, 1f, 0f, 0f)
        Matrix.multiplyMM(partMatrix, 0, carMatrix, 0, tempMatrix, 0)
        if (isFront) {
            shader.draw(wheelTireFront, vpMatrix, partMatrix, shininess = 8f, specular = 0.14f)
            shader.draw(wheelRimFront, vpMatrix, partMatrix, tintArgb = rimColor, shininess = 56f, specular = 0.75f)
            shader.draw(sidewallFront, vpMatrix, partMatrix, tintArgb = sidewallColor, shininess = 18f, specular = 0.25f)
        } else {
            shader.draw(wheelTireRear, vpMatrix, partMatrix, shininess = 8f, specular = 0.14f)
            shader.draw(wheelRimRear, vpMatrix, partMatrix, tintArgb = rimColor, shininess = 56f, specular = 0.75f)
            shader.draw(sidewallRear, vpMatrix, partMatrix, tintArgb = sidewallColor, shininess = 18f, specular = 0.25f)
        }
    }
}
