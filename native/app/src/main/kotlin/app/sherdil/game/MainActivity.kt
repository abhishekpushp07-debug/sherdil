package app.sherdil.game

import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.view.View
import android.util.Log
import app.sherdil.game.expedition.ExpeditionView
import app.sherdil.game.expedition.ValleyData
import android.view.WindowInsets
import android.view.WindowInsetsController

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

    private fun showTitle() {
        val title = TitleView(this)
        setContentView(title)
        title.setOnClickListener {
            title.loading()
            val request = ++launchId
            val assets = applicationContext.assets
            Thread({
                val data = runCatching { ValleyData.load(assets) }
                runOnUiThread {
                    if (isDestroyed || isFinishing || request != launchId) return@runOnUiThread
                    data.fold({ valley ->
                        val view = ExpeditionView(this, valley)
                        expedition = view
                        setContentView(view)
                        if (foreground) view.resume()
                    }, { error ->
                        Log.e("SherdilValley", "Cannot load local landscape", error)
                        title.retry()
                    })
                }
            }, "ChowkiAssets").start()
        }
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
