package app.sherdil.game

import android.app.Activity
import android.app.ActivityManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.Toast
import android.widget.Button
import app.sherdil.game.campaign.ChapterMenu
import app.sherdil.game.campaign.ChapterRecord
import app.sherdil.game.campaign.ChapterRun
import app.sherdil.game.campaign.operationName
import kotlin.math.ceil
import app.sherdil.game.expedition.ExpeditionView
import app.sherdil.game.expedition.ValleyData
import app.sherdil.game.expedition.tryGraphics

class MainActivity : Activity() {
    private val session: SessionSource = NoSession
    private val enemyBlood by lazy {
        EnemyBloodPreference(getSharedPreferences("visual_preferences", MODE_PRIVATE))
    }
    private val chapterLanguage by lazy {
        ChapterLanguagePreference(getSharedPreferences("chapter_preferences", MODE_PRIVATE))
    }

    private var expedition: ExpeditionView? = null
    private var launchId = 0
    private var foreground = false
    private var selecting = false
    private var operation = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (session.showTitle()) showTitle()
        enterImmersiveMode()
    }

    private fun showChapters(previous: ChapterRun? = null) {
        launchId++
        expedition?.release()
        expedition = null
        selecting = true
        operation = 0
        val store = getSharedPreferences("chapter_progress", MODE_PRIVATE)
        val record = ChapterRecord(store.getString("best", "").orEmpty())
        setContentView(ChapterMenu(
            this, previous, record, chapterLanguage.radioLanguage,
            chooseLanguage = { chapterLanguage.radioLanguage = it },
            select = { showTitle(route = it) },
            home = { showTitle() },
        ))
    }

    private fun saveWin(run: ChapterRun) {
        val store = getSharedPreferences("chapter_progress", MODE_PRIVATE)
        val record = ChapterRecord(store.getString("best", "").orEmpty())
        record.record(run)
        store.edit().putString("best", record.encode()).apply()
    }

    private fun finished(view: ExpeditionView, run: ChapterRun) {
        if (view === expedition && !isDestroyed && !isFinishing) showChapters(run)
    }

    private fun showTitle(retry: Boolean = false, route: Int = 0) {
        selecting = false
        operation = route
        val title = TitleView(this)
        if (retry) title.retry()
        val bloodToggle = Switch(this).apply {
            id = R.id.enemy_blood_toggle
            setText(R.string.enemy_blood)
            setTextColor(0xffffefda.toInt())
            minimumHeight = ceil(48 * resources.displayMetrics.density).toInt()
            isChecked = enemyBlood.enabled
            setOnCheckedChangeListener { _, enabled -> enemyBlood.enabled = enabled }
        }
        val chapters = Button(this).apply {
            text = "Chapters  02 – 04"
            textSize = 13f
            setTextColor(0xfff0cf92.toInt())
            setBackgroundColor(0xff142830.toInt())
            setOnClickListener { showChapters() }
        }
        val screen = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xff091419.toInt())
            addView(title, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
            addView(LinearLayout(this@MainActivity).apply {
                gravity = Gravity.CENTER
                addView(chapters, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
                addView(bloodToggle, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
            }, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        }
        setContentView(screen)
        title.setOnClickListener {
            // Sideloaded builds bypass the manifest's GLES filter. A zero version means unknown.
            val version = getSystemService(ActivityManager::class.java)?.deviceConfigurationInfo?.reqGlEsVersion ?: 0
            if (version in 1 until 0x00030000) {
                Toast.makeText(this, "Chowki 7 needs OpenGL ES 3.0.", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            val mission = route != 0 || title.mission
            title.loading(if (route == 0) null else operationName(route))
            bloodToggle.isEnabled = false
            chapters.isEnabled = false
            val request = ++launchId
            val assets = applicationContext.assets
            Thread({
                val data = runCatching { ValleyData.load(assets, mission, route) }
                runOnUiThread {
                    if (isDestroyed || isFinishing || request != launchId) return@runOnUiThread
                    val valley = data.getOrElse { error ->
                        Log.e("SherdilValley", "Cannot load local landscape", error)
                        if (route != 0) return@runOnUiThread showTitle(retry = true)
                        title.retry()
                        bloodToggle.isEnabled = true
                        chapters.isEnabled = true
                        return@runOnUiThread
                    }
                    valley.mission?.start?.session?.bursts?.bloodEnabled = enemyBlood.enabled
                    val view = tryGraphics {
                        ExpeditionView(this, valley, ::surfaceFailed, ::finished, ::saveWin,
                            radioLanguage = chapterLanguage.radioLanguage)
                    }.getOrElse { error ->
                        Log.e("SherdilValley", "Cannot initialize graphics", error)
                        if (route != 0) return@runOnUiThread showTitle(retry = true)
                        title.retry()
                        bloodToggle.isEnabled = true
                        chapters.isEnabled = true
                        return@runOnUiThread
                    }
                    expedition = view
                    screen.removeView(title)
                    setContentView(view)
                    view.keepTitleUntilReady(title)
                    if (foreground) view.resume()
                }
            }, "ChowkiAssets").start()
        }
        if (route != 0) title.performClick()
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
        if (selecting) return showTitle()
        if (operation != 0) return showChapters()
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
