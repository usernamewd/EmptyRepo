package com.doom.android

import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity

/**
 * GameActivity
 *
 * Hosts the full-screen DOOM game view.  It consists of:
 *   1. [DoomSurfaceView]  — the SurfaceView that the native engine renders into.
 *   2. [TouchControlsView] — transparent overlay with D-pad + action buttons.
 *
 * The WAD path is passed via Intent extra [EXTRA_WAD_PATH].
 */
class GameActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_WAD_PATH = "com.doom.android.WAD_PATH"
    }

    private lateinit var doomSurface:    DoomSurfaceView
    private lateinit var touchControls:  TouchControlsView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Keep screen on, full-screen
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setImmersive()

        setContentView(R.layout.activity_game)

        doomSurface   = findViewById(R.id.doom_surface)
        touchControls = findViewById(R.id.touch_controls)

        val wadPath = intent.getStringExtra(EXTRA_WAD_PATH)
            ?: throw IllegalArgumentException("No WAD path provided")

        doomSurface.setWadPath(wadPath)
    }

    override fun onResume() {
        super.onResume()
        setImmersive()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) setImmersive()
    }

    override fun onBackPressed() {
        // Route Back to the in-game menu instead of finishing
        DoomEngine.nativePause()
    }

    private fun setImmersive() {
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_FULLSCREEN
        )
    }
}
