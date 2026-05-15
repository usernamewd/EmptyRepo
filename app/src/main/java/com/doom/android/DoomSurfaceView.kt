package com.doom.android

import android.content.Context
import android.util.AttributeSet
import android.util.Log
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView

/**
 * DoomSurfaceView
 *
 * A [SurfaceView] whose [Surface] is handed to the native DOOM engine.
 * The engine renders directly into this surface's pixel buffer at 320×200
 * via ANativeWindow; Android scales it to fill the view.
 */
class DoomSurfaceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : SurfaceView(context, attrs), SurfaceHolder.Callback {

    companion object {
        private const val TAG = "DoomSurface"
    }

    private var wadPath: String? = null
    private var engineStarted = false

    init {
        holder.addCallback(this)
        // Request a fixed-size 320×200 surface — the display scaler handles upscaling
        holder.setFixedSize(320, 200)
    }

    fun setWadPath(path: String) {
        wadPath = path
        // If the surface is already ready, start immediately
        if (holder.surface.isValid && !engineStarted) {
            startEngine(holder.surface)
        }
    }

    // ------------------------------------------------------------------
    // SurfaceHolder.Callback
    // ------------------------------------------------------------------

    override fun surfaceCreated(holder: SurfaceHolder) {
        Log.d(TAG, "surfaceCreated")
        // Wait for surfaceChanged which guarantees size is set
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        Log.d(TAG, "surfaceChanged ${width}x${height}")
        DoomEngine.nativeSurfaceChanged(holder.surface)

        if (!engineStarted && wadPath != null) {
            startEngine(holder.surface)
        }
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        Log.d(TAG, "surfaceDestroyed")
        DoomEngine.nativeSurfaceDestroyed()
    }

    // ------------------------------------------------------------------

    private fun startEngine(surface: Surface) {
        val path = wadPath ?: return
        if (engineStarted) return
        engineStarted = true

        Log.i(TAG, "Starting DOOM engine with WAD: $path")
        // nativeInit launches the DOOM game loop on its own pthread
        DoomEngine.nativeInit(path)
    }
}
