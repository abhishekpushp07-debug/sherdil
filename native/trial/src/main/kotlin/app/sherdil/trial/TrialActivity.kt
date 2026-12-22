package app.sherdil.trial

import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.Choreographer
import android.view.Gravity
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.TextView
import app.sherdil.trial.TrialTouch.Action
import com.google.android.filament.Engine
import com.google.android.filament.SwapChain
import com.google.android.filament.gltfio.Gltfio

class TrialActivity : Activity(), SurfaceHolder.Callback, Choreographer.FrameCallback {
    companion object {
        private const val TAG = "SherdilTrial"
    }

    private lateinit var engine: Engine
    private lateinit var renderer: TrialRenderer
    private lateinit var surfaceView: SurfaceView
    private var swapChain: SwapChain? = null

    private val choreographer = Choreographer.getInstance()
    private var resumed = false
    private var hasSurfaceSize = false
    private var framesActive = false
    private var callbackTotal = 0L
    private var intervalStart = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            TrialAssets.load(assets::open, ::startTrial)
        } catch (error: TrialAssetException) {
            Log.e(TAG, "Trial asset error ${error.message}")
            setContentView(TextView(this).apply {
                gravity = Gravity.CENTER
                text = getString(R.string.asset_error, error.path)
            })
        }
    }

    private fun startTrial(loaded: TrialAssets) {
        // Gltfio initializes Filament before loading its own JNI library.
        Gltfio.init()
        Log.i(TAG, "Filament and gltfio JNI initialized")
        engine = Engine.create(Engine.Backend.OPENGL)
        check(engine.isValid && engine.backend == Engine.Backend.OPENGL)
        Log.i(TAG, "engine created id=${System.identityHashCode(engine)} backend=${engine.backend} valid=true")
        val traceDirectory = if (intent.getBooleanExtra("trace", false)) filesDir else null
        renderer = if (intent.getStringExtra("scene") == EmptyScene.id) {
            TrialRenderer(engine, loaded, EmptyScene, traceDirectory)
        } else {
            TrialRenderer(engine, loaded, traceDirectory = traceDirectory)
        }
        surfaceView = SurfaceView(this).apply {
            contentDescription = getString(R.string.app_name)
            setOnTouchListener(::onSurfaceTouch)
            holder.addCallback(this@TrialActivity)
        }
        setContentView(surfaceView)
    }

    private fun onSurfaceTouch(view: View, event: MotionEvent): Boolean {
        if (!framesActive) return false
        val touch = renderer.touch
        // MotionEvent positions already exclude the view's offset and window insets.
        fun send(index: Int, action: Action) = touch.send(
            action, event.getPointerId(index), event.getX(index), event.getY(index), view.width, view.height
        )
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                touch.cancelAll()
                return send(event.actionIndex, Action.DOWN)
            }
            MotionEvent.ACTION_POINTER_DOWN -> send(event.actionIndex, Action.DOWN)
            MotionEvent.ACTION_MOVE -> for (i in 0 until event.pointerCount) send(i, Action.MOVE)
            MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_UP -> {
                val canceled = Build.VERSION.SDK_INT >= 33 && event.flags and MotionEvent.FLAG_CANCELED != 0
                send(event.actionIndex, if (canceled) Action.CANCEL else Action.UP)
            }
            MotionEvent.ACTION_CANCEL -> touch.cancelAll()
            else -> return false
        }
        return true
    }

    override fun onResume() {
        super.onResume()
        enterImmersiveMode()
        if (!::surfaceView.isInitialized) return
        resumed = true
        Log.i(TAG, "resume callbacks=$callbackTotal")
        updateFrameDelivery()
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

    override fun onPause() {
        if (::surfaceView.isInitialized) {
            resumed = false
            updateFrameDelivery()
            Log.i(TAG, "pause callbacks=$callbackTotal")
        }
        super.onPause()
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        val surface = holder.surface
        check(surface.isValid && swapChain == null)
        val chain = engine.createSwapChain(surface)
        swapChain = chain
        engine.flushAndWait()
        check(engine.isValidSwapChain(chain))
        val frame = holder.surfaceFrame
        Log.i(TAG, "surface valid=true size=${frame.width()}x${frame.height()} " +
            "swapChain valid=true engineId=${System.identityHashCode(engine)}")
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        hasSurfaceSize = width > 0 && height > 0
        if (hasSurfaceSize) renderer.resize(width, height)
        updateFrameDelivery()
    }

    private fun updateFrameDelivery() {
        val ready = resumed && swapChain != null && hasSurfaceSize
        if (ready == framesActive) return
        framesActive = ready
        if (ready) {
            intervalStart = callbackTotal
            choreographer.postFrameCallback(this)
        } else {
            choreographer.removeFrameCallback(this)
            renderer.pause()
        }
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!framesActive) return
        val chain = swapChain ?: return
        callbackTotal++
        val interval = callbackTotal - intervalStart
        if (interval == 1L || interval == 3L) {
            Log.i(TAG, "frame interval=$interval callbacks=$callbackTotal")
        }
        renderer.draw(chain, frameTimeNanos)
        choreographer.postFrameCallback(this)
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) = releaseSwapChain()

    private fun releaseSwapChain() {
        hasSurfaceSize = false
        updateFrameDelivery()
        val chain = swapChain ?: return
        swapChain = null
        engine.destroySwapChain(chain)
        // Android may reclaim the surface as soon as surfaceDestroyed returns.
        engine.flushAndWait()
        Log.i(TAG, "swapChain destroyed and flushed")
    }

    override fun onDestroy() {
        if (::surfaceView.isInitialized) {
            surfaceView.holder.removeCallback(this)
            releaseSwapChain()
            renderer.destroy()
            engine.destroy()
            Log.i(TAG, "engine destroyed id=${System.identityHashCode(engine)}")
        }
        super.onDestroy()
    }
}
