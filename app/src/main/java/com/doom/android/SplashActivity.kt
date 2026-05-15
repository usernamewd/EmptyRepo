package com.doom.android

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * SplashActivity
 *
 * First screen the user sees.  Checks whether DOOM1.WAD is present:
 *   • If yes  → immediately launches GameActivity.
 *   • If no   → shows a download UI, downloads the shareware WAD,
 *               then launches GameActivity.
 */
class SplashActivity : AppCompatActivity() {

    private lateinit var tvStatus:   TextView
    private lateinit var tvSubtitle: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var btnRetry:   Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Full-screen immersive
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setImmersive()

        setContentView(R.layout.activity_splash)

        tvStatus    = findViewById(R.id.tv_status)
        tvSubtitle  = findViewById(R.id.tv_subtitle)
        progressBar = findViewById(R.id.progress_bar)
        btnRetry    = findViewById(R.id.btn_retry)

        btnRetry.setOnClickListener { startDownload() }

        checkAndProceed()
    }

    private fun checkAndProceed() {
        if (WadManager.isWadReady(this)) {
            launchGame()
        } else {
            showDownloadUi()
            startDownload()
        }
    }

    private fun showDownloadUi() {
        tvStatus.text    = "DOOM"
        tvSubtitle.text  = "Downloading shareware WAD…"
        progressBar.visibility = View.VISIBLE
        btnRetry.visibility    = View.GONE
    }

    private fun startDownload() {
        btnRetry.visibility = View.GONE
        progressBar.visibility = View.VISIBLE
        tvSubtitle.text = "Downloading doom1.wad (shareware)…"

        lifecycleScope.launch {
            try {
                WadManager.downloadWad(this@SplashActivity) { pct ->
                    lifecycleScope.launch(Dispatchers.Main) {
                        progressBar.progress = pct
                        tvSubtitle.text = "Downloading… $pct%"
                    }
                }
                withContext(Dispatchers.Main) {
                    tvSubtitle.text = "Download complete!"
                    launchGame()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    tvSubtitle.text = "Download failed: ${e.message}"
                    progressBar.visibility = View.GONE
                    btnRetry.visibility    = View.VISIBLE
                }
            }
        }
    }

    private fun launchGame() {
        val intent = Intent(this, GameActivity::class.java)
        intent.putExtra(GameActivity.EXTRA_WAD_PATH,
                        WadManager.wadFile(this).absolutePath)
        startActivity(intent)
        finish()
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
