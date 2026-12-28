package com.example.game3d

/**
 * Lock-free volatile input bridge between Jetpack Compose multi-touch buttons
 * and the 60fps OpenGL simulation thread.
 */
class RaceInputState {
    @Volatile var steerLeft: Boolean = false
    @Volatile var steerRight: Boolean = false
    @Volatile var gas: Boolean = false
    @Volatile var brake: Boolean = false
    @Volatile var reverse: Boolean = false
    @Volatile var drsBoost: Boolean = false

    @Volatile var garageYawOffset: Float = 0.55f
    @Volatile var garagePitchOffset: Float = 0.28f
    @Volatile var garageZoom: Float = 7.4f
    @Volatile var garageTestDrs: Boolean = false

    fun clearRaceInputs() {
        steerLeft = false
        steerRight = false
        gas = false
        brake = false
        reverse = false
        drsBoost = false
    }

    fun applyGarageDrag(dx: Float, dy: Float) {
        garageYawOffset -= dx * 0.0085f
        garagePitchOffset = (garagePitchOffset + dy * 0.0055f).coerceIn(0.08f, 0.95f)
    }

    fun applyGarageZoom(scaleFactor: Float) {
        garageZoom = (garageZoom / scaleFactor).coerceIn(4.4f, 11.5f)
    }
}
