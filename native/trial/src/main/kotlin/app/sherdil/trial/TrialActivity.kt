package app.sherdil.trial

import android.app.Activity
import android.os.Bundle
import android.util.Log
import android.view.SurfaceHolder
import android.view.SurfaceView
import com.google.android.filament.Engine
import com.google.android.filament.SwapChain
import com.google.android.filament.gltfio.Gltfio

class TrialActivity : Activity(), SurfaceHolder.Callback {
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

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) = Unit

    override fun surfaceDestroyed(holder: SurfaceHolder) = releaseSwapChain()

    private fun releaseSwapChain() {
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
