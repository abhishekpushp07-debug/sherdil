package app.sherdil.game.expedition

import android.content.Context
import android.util.Log
import android.view.Choreographer
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.widget.FrameLayout
import app.sherdil.game.layout.layoutClass
import app.sherdil.game.layout.needsTurn
import com.google.android.filament.Filament
import kotlin.math.min

/** An exploratory camera. The mission clock stays separate from the display callback. */
internal class ExpeditionView(
    context: Context,
    data: ValleyData,
    private val surfaceFailed: (ExpeditionView, Throwable) -> Unit,
) :
    FrameLayout(context), SurfaceHolder.Callback, Choreographer.FrameCallback {
    private val surface = SurfaceView(context)
    private val walk = Walk()
    private val overlay = SurveyOverlay(context, walk)
    private val frames = Choreographer.getInstance()
    private val renderer: ValleyRenderer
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
        addView(overlay)
        isClickable = true
        renderer = ValleyRenderer(data)
    }

    private fun requestFrame() {
        if (resumed && ready && !upright && !queued) {
            frames.postFrameCallback(this)
            queued = true
        }
    }

    private fun halt() {
        if (queued) frames.removeFrameCallback(this)
        queued = false
        last = 0L
        resetTouch()
    }

    private fun resetTouch() {
        moveId = -1
        turnId = -1
        walk.cancel()
        overlay.hideStick()
    }

    fun resume() {
        resumed = true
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
        if (upright) return halt()
        renderer.resize(width, height)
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
        if (last != 0L) walk.step((frameTimeNanos - last) / 1e9)
        last = frameTimeNanos
        val submitted = renderer.draw(walk, frameTimeNanos)
        if (submitted && priming > 0 && --priming == 0) Log.i("SherdilValley", "Ready ${width}x$height")
        if (!submitted || walk.moving || priming > 0) requestFrame() else last = 0L
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!ready || upright || !resumed) return false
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
        surface.holder.removeCallback(this)
        renderer.destroy()
    }
}
