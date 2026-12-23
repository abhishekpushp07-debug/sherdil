package app.sherdil.game

import android.app.Activity
import android.app.ActivityManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.Toast
import app.sherdil.game.expedition.ExpeditionView
import app.sherdil.game.expedition.ValleyData
import app.sherdil.game.expedition.tryGraphics

class MainActivity : Activity() {
    private val session: SessionSource = NoSession

    private var expedition: ExpeditionView? = null
    private var launchId = 0
    private var foreground = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (session.showTitle()) showTitle()
        enterImmersiveMode()
    }

    private fun showTitle(retry: Boolean = false) {
        val title = TitleView(this)
        if (retry) title.retry()
        setContentView(title)
        title.setOnClickListener {
            // Sideloaded builds bypass the manifest's GLES filter. A zero version means unknown.
            val version = getSystemService(ActivityManager::class.java)?.deviceConfigurationInfo?.reqGlEsVersion ?: 0
            if (version in 1 until 0x00030000) {
                Toast.makeText(this, "Chowki 7 needs OpenGL ES 3.0.", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            val mission = title.mission
            title.loading()
            val request = ++launchId
            val assets = applicationContext.assets
            Thread({
                val data = runCatching { ValleyData.load(assets, mission) }
                runOnUiThread {
                    if (isDestroyed || isFinishing || request != launchId) return@runOnUiThread
                    val valley = data.getOrElse { error ->
                        Log.e("SherdilValley", "Cannot load local landscape", error)
                        title.retry()
                        return@runOnUiThread
                    }
                    val view = tryGraphics { ExpeditionView(this, valley, ::surfaceFailed) }.getOrElse { error ->
                        Log.e("SherdilValley", "Cannot initialize graphics", error)
                        title.retry()
                        return@runOnUiThread
                    }
                    expedition = view
                    setContentView(view)
                    view.keepTitleUntilReady(title)
                    if (foreground) view.resume()
                }
            }, "ChowkiAssets").start()
        }
    }

    private fun surfaceFailed(source: ExpeditionView, error: Throwable) {
        if (source !== expedition || isDestroyed || isFinishing) return
        Log.e("SherdilValley", "Cannot open graphics surface", error)
        expedition = null
        source.release()
        showTitle(retry = true)
    }

    override fun onResume() {
        super.onResume()
        foreground = true
        enterImmersiveMode()
        expedition?.resume()
    }

    override fun onPause() {
        expedition?.pause()
        foreground = false
        super.onPause()
    }

    @Deprecated("Back from the valley returns to the title")
    override fun onBackPressed() {
        val view = expedition ?: return super.onBackPressed()
        view.release()
        expedition = null
        showTitle()
    }

    override fun onDestroy() {
        launchId++
        expedition?.release()
        expedition = null
        super.onDestroy()
    }

    @Suppress("DEPRECATION")
    private fun enterImmersiveMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.apply {
                systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                hide(WindowInsets.Type.systemBars())
            }
        } else {
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
        }
    }
}
