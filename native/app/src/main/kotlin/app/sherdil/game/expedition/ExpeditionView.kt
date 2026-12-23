package app.sherdil.game.expedition

import android.content.Context
import android.util.Log
import android.view.Choreographer
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.widget.FrameLayout
import app.sherdil.game.TitleView
import app.sherdil.game.campaign.ChapterCast
import app.sherdil.game.campaign.ChapterHud
import app.sherdil.game.campaign.ChapterRun
import app.sherdil.game.campaign.Orders
import app.sherdil.game.campaign.Result
import app.sherdil.game.night.ChaseCamera
import app.sherdil.game.night.FieldAudio
import app.sherdil.game.night.FieldMix
import app.sherdil.game.night.NightHud
import app.sherdil.game.night.NightFrames
import app.sherdil.rules.Status
import app.sherdil.game.layout.layoutClass
import app.sherdil.game.layout.needsTurn
import app.sherdil.game.words.GameLanguage
import com.google.android.filament.Filament
import kotlin.math.min

/** An exploratory camera. The mission clock stays separate from the display callback. */
internal class ExpeditionView(
    context: Context,
    data: ValleyData,
    private val surfaceFailed: (ExpeditionView, Throwable) -> Unit,
    private val chapterEnded: (ExpeditionView, ChapterRun) -> Unit = { _, _ -> },
    onWin: (ChapterRun) -> Unit = {},
    radioLanguage: GameLanguage = GameLanguage.HINGLISH,
) :
    FrameLayout(context), SurfaceHolder.Callback, Choreographer.FrameCallback {
    private val surface = SurfaceView(context)
    private val walk = Walk()
    private val route = if (data.operation > 0) ChapterRun(data.operation, onWin) else null
    private val soundtrack = data.soundtrack
    private val cast = route?.let { run ->
        ChapterCast(checkNotNull(data.mission).start).apply { sync(run.chapter, Orders()) }
    }
    private val field = route?.let { ChapterHud(context, it, radioLanguage) }
    private var reported = false
    private val patrol = if (route == null) data.mission?.start else null
    private val session = patrol?.session
    private val chase = if (session != null) ChaseCamera() else null
    private val pictures = NightFrames()
    private val hud = if (patrol != null) NightHud(context, patrol, chase!!, ::requestFrame) else null
    private var loading: TitleView? = null
    private val overlay = SurveyOverlay(context, walk)
    private val frames = Choreographer.getInstance()
    private val renderer: ValleyRenderer
    private val audio: FieldAudio?
    private var resumed = false
    private var ready = false
    private var failed = false
    private var queued = false
    private var upright = false
    private var last = 0L
    private var priming = 3
    private var moveId = -1
    private var turnId = -1
    private var originX = 0f
    private var originY = 0f
    private var lastX = 0f
    private var lastY = 0f

    init {
        Filament.init()
        surface.holder.addCallback(this)
        addView(surface)
        if (field != null) addView(field)
        if (hud != null) addView(hud)
        addView(overlay)
        isClickable = true
        renderer = ValleyRenderer(data)
        audio = if (soundtrack != null) {
            FieldAudio(context, soundtrack::render, soundtrack::enable)
        } else if (session == null) null else {
            val mix = FieldMix()
            val lens = checkNotNull(chase)
            val stage = checkNotNull(patrol)
            session.sound = { mix.observe(stage, lens.yawDegrees) }
            FieldAudio(context, mix)
        }
    }

    fun keepTitleUntilReady(title: TitleView) {
        loading = title
        addView(title)
    }

    private fun requestFrame() {
        if (resumed && ready && !upright && !queued) {
            frames.postFrameCallback(this)
            queued = true
        }
    }

    private fun halt() {
        audio?.pause()
        patrol?.pauseLanding()
        if (queued) frames.removeFrameCallback(this)
        queued = false
        last = 0L
        resetTouch()
    }

    private fun resetTouch() {
        moveId = -1
        turnId = -1
        walk.cancel()
        field?.cancelTouch()
        route?.pause()
        hud?.cancelTouch()
        overlay.hideStick()
    }

    fun resume() {
        chase?.assistance?.reducedMotion = !android.animation.ValueAnimator.areAnimatorsEnabled()
        resumed = true
        if (ready && !upright) audio?.resume()
        priming = 3
        requestFrame()
    }

    fun pause() {
        resumed = false
        halt()
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        if (failed) return
        tryGraphics { renderer.connect(holder.surface) }.onFailure { error ->
            failed = true
            ready = false
            halt()
            // Let SurfaceView finish delivering its callbacks before removing the failed view.
            post { surfaceFailed(this, error) }
        }
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        if (failed) return
        ready = width > 0 && height > 0
        if (!ready) return halt()
        resetTouch()
        upright = needsTurn("play", layoutClass(width, height))
        overlay.turnCard(upright)
        overlay.visibility = if (hud == null && route == null || upright) VISIBLE else GONE
        hud?.visibility = if (upright) GONE else VISIBLE
        field?.visibility = if (upright) GONE else VISIBLE
        loading?.visibility = if (upright) GONE else VISIBLE
        if (upright) return halt()
        pictures.reset()
        renderer.resize(width, height, chase)
        route?.lens?.resize(width, height)
        if (resumed) audio?.resume()
        priming = 3
        requestFrame()
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        ready = false
        halt()
        renderer.disconnect()
    }

    override fun doFrame(frameTimeNanos: Long) {
        queued = false
        if (!resumed || !ready || upright) return
        val submitted = if (route != null) {
            val controls = checkNotNull(field)
            val bodies = checkNotNull(cast)
            val ticks = if (priming > 0) 0 else route.frame(frameTimeNanos, controls::input) {
                bodies.sync(route.chapter, it)
                soundtrack?.observe(route.chapter)
            }
            if (ticks == 0 && priming == 0 && last == route.ticks) {
                if (!reported) requestFrame()
                return
            }
            tryGraphics { renderer.draw(route, bodies.world, frameTimeNanos) }.getOrElse { error ->
                failed = true
                ready = false
                halt()
                post { surfaceFailed(this, error) }
                return
            }.also { drawn ->
                if (drawn) {
                    last = route.ticks
                    controls.invalidate()
                    if (!reported && route.chapter.result != Result.LIVE) {
                        reported = true
                        controls.cancelTouch()
                        post { chapterEnded(this, route) }
                    }
                }
            }
        } else if (session == null) {
            if (last != 0L) walk.step((frameTimeNanos - last) / 1e9)
            last = frameTimeNanos
            renderer.draw(walk, frameTimeNanos)
        } else {
            val live = checkNotNull(patrol)
            if (priming == 0) {
                session.frame(frameTimeNanos)
                live.present(frameTimeNanos)
            }
            val lens = checkNotNull(chase)
            if (priming == 0 && !pictures.changed(session.run, live.presentationTick, lens.revision)) {
                if (session.world.status == Status.PLAYING || live.settling) requestFrame()
                return
            }
            renderer.draw(session, lens, frameTimeNanos).also {
                if (it) {
                    pictures.presented(session.run, live.presentationTick, lens.revision)
                    hud!!.refresh()
                }
            }
        }
        if (submitted && priming > 0 && --priming == 0) {
            loading?.let { removeView(it) }
            loading = null
            val kind = if (route != null) "Operation-${route.operation}" else if (session != null) "PehliRaat" else "Survey"
            Log.i("SherdilValley", "Ready ${width}x$height $kind")
        }
        if (!submitted || (route != null && !reported) || session?.world?.status == Status.PLAYING || patrol?.settling == true ||
            walk.moving || priming > 0) requestFrame() else last = 0L
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!ready || upright || !resumed || session != null) return false
        val index = event.actionIndex
        val radius = min(width, height) * 0.13f
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                if (event.actionMasked == MotionEvent.ACTION_DOWN) resetTouch()
                val x = event.getX(index)
                val y = event.getY(index)
                if (x < width * 0.43f && moveId < 0) {
                    moveId = event.getPointerId(index)
                    originX = x
                    originY = y
                    overlay.stick(x, y, radius, 0f, 0f)
                } else if (turnId < 0) {
                    turnId = event.getPointerId(index)
                    lastX = x
                    lastY = y
                }
            }
            MotionEvent.ACTION_MOVE -> for (i in 0 until event.pointerCount) {
                val x = event.getX(i)
                val y = event.getY(i)
                when (event.getPointerId(i)) {
                    moveId -> {
                        walk.input((x - originX) / radius, (y - originY) / radius)
                        overlay.stick(originX, originY, radius, x - originX, y - originY)
                    }
                    turnId -> {
                        walk.turn((x - lastX) * 148.0 / width, (lastY - y) * 78.0 / height)
                        lastX = x
                        lastY = y
                        overlay.heading()
                    }
                }
                requestFrame()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                when (event.getPointerId(index)) {
                    moveId -> {
                        walk.cancel()
                        moveId = -1
                        overlay.hideStick()
                    }
                    turnId -> turnId = -1
                }
            }
            MotionEvent.ACTION_CANCEL -> resetTouch()
        }
        return true
    }

    fun release() {
        pause()
        session?.sound = null
        audio?.close()
        surface.holder.removeCallback(this)
        renderer.destroy()
    }
}
