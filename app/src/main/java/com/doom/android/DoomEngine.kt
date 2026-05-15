package com.doom.android

import android.view.Surface

/**
 * Thin Kotlin wrapper around the native DOOM JNI bridge.
 * All methods are static (called on the companion object / class level).
 */
object DoomEngine {

    init {
        System.loadLibrary("doom")
    }

    // ---------------------------------------------------------------
    // JNI declarations — implemented in doom_jni.c
    // ---------------------------------------------------------------

    /** Start the DOOM game-loop thread with the given WAD file path. */
    @JvmStatic external fun nativeInit(wadPath: String)

    /** Notify native side that a new Surface is ready for rendering. */
    @JvmStatic external fun nativeSurfaceChanged(surface: Surface)

    /** Notify native side that the Surface has been destroyed. */
    @JvmStatic external fun nativeSurfaceDestroyed()

    /**
     * Inject a button press or release.
     *
     * @param buttonId  One of the [ButtonId] constants.
     * @param pressed   true = key-down, false = key-up.
     */
    @JvmStatic external fun nativeKeyEvent(buttonId: Int, pressed: Boolean)

    /**
     * Feed a touch-drag delta so the right-hand look area turns the player.
     *
     * @param dx  Horizontal delta in screen pixels (positive = right).
     * @param dy  Vertical delta in screen pixels (positive = down).
     */
    @JvmStatic external fun nativeSetLookDelta(dx: Float, dy: Float)

    /** Send an Escape keypress to open/close the menu. */
    @JvmStatic external fun nativePause()

    // ---------------------------------------------------------------
    // Button ID constants (must match doom_jni.c switch table)
    // ---------------------------------------------------------------
    object ButtonId {
        const val FORWARD      = 0
        const val BACKWARD     = 1
        const val TURN_LEFT    = 2
        const val TURN_RIGHT   = 3
        const val STRAFE_LEFT  = 4
        const val STRAFE_RIGHT = 5
        const val FIRE         = 6
        const val USE          = 7
        const val RUN          = 8
        const val STRAFE_MODE  = 9
        const val WEAPON_NEXT  = 10
        const val WEAPON_PREV  = 11
        const val MENU         = 12
        const val CONFIRM      = 13
        const val AUTOMAP      = 14
    }
}
