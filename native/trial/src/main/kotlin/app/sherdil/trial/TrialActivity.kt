package app.sherdil.trial

import android.app.Activity
import android.os.Bundle
import android.util.Log
import android.view.Choreographer
import android.view.SurfaceHolder
import android.view.SurfaceView
import com.google.android.filament.Engine
import com.google.android.filament.SwapChain
import com.google.android.filament.gltfio.Gltfio

class TrialActivity : Activity(), SurfaceHolder.Callback, Choreographer.FrameCallback {
    companion object {
        private const val TAG = "SherdilTrial"

        init {
            // Gltfio initializes Filament before loading its own JNI library.
            Gltfio.init()
            Log.i(TAG, "Filament and gltfio JNI initialized")
        }
    }

    private lateinit var engine: Engine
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
        engine = Engine.create(Engine.Backend.OPENGL)
        check(engine.isValid && engine.backend == Engine.Backend.OPENGL)
        Log.i(TAG, "engine created id=${System.identityHashCode(engine)} backend=${engine.backend} valid=true")
        surfaceView = SurfaceView(this).apply {
            contentDescription = getString(R.string.app_name)
            holder.addCallback(this@TrialActivity)
        }
        setContentView(surfaceView)
    }

    override fun onResume() {
        super.onResume()
        resumed = true
        Log.i(TAG, "resume callbacks=$callbackTotal")
        updateFrameDelivery()
    }

    override fun onPause() {
        resumed = false
        updateFrameDelivery()
        Log.i(TAG, "pause callbacks=$callbackTotal")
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
        }
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!framesActive) return
        callbackTotal++
        val interval = callbackTotal - intervalStart
        if (interval == 1L || interval == 3L) {
            Log.i(TAG, "frame interval=$interval callbacks=$callbackTotal")
        }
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
        surfaceView.holder.removeCallback(this)
        releaseSwapChain()
        engine.destroy()
        Log.i(TAG, "engine destroyed id=${System.identityHashCode(engine)}")
        super.onDestroy()
    }
}
