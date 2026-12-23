package app.sherdil.trial

import android.util.Log
import com.google.android.filament.Camera
import com.google.android.filament.Engine
import com.google.android.filament.Fence
import com.google.android.filament.Renderer
import com.google.android.filament.SwapChain
import com.google.android.filament.View
import com.google.android.filament.Viewport
import java.io.File

internal class TrialRenderer(
    private val engine: Engine,
    assets: TrialAssets,
    private val content: TrialScene = TriangleScene(),
    traceDirectory: File? = null,
) {
    private val renderer = engine.createRenderer()
    private val buffers = TrialBuffers(engine)
    private val scene = content.open(engine, assets, buffers)
    private val cameraId = engine.entityManager.create()
    private val camera = engine.createCamera(cameraId)
    private val view = engine.createView()
    private val clock = TrialClock()
    private val trace = traceDirectory?.let { TrialFrameTrace(it, content.id) }
    private var updates = 0L
    private var draws = 0L
    private var warmupFence: Fence? = null
    private var warmedUp = false
    val touch = TrialTouch(content)

    init {
        Log.i("SherdilTrial", "scene=${content.id} open")
        // Raw RGBA for the default non-sRGB swap chain.
        renderer.clearOptions = Renderer.ClearOptions().apply {
            clear = true
            clearColor = floatArrayOf(12f / 255f, 28f / 255f, 44f / 255f, 1f)
        }
        view.scene = scene
        camera.lookAt(0.0, 0.0, 2.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0)
        view.camera = camera
        view.isPostProcessingEnabled = false
        view.dithering = View.Dithering.NONE
    }

    fun resize(width: Int, height: Int) {
        val current = view.viewport
        if (current.width == width && current.height == height) return
        touch.resize(width, height)
        view.viewport = Viewport(0, 0, width, height)
        val shortSide = minOf(width, height).toDouble()
        val x = width / shortSide
        val y = height / shortSide
        camera.setProjection(Camera.Projection.ORTHO, -x, x, -y, y, 0.1, 10.0)
        Log.i("SherdilTrial", "viewport width=$width height=$height engineId=${System.identityHashCode(engine)}")
    }

    fun pause() {
        touch.cancelAll()
        clock.pause()
    }

    fun draw(chain: SwapChain, frameTimeNanos: Long) {
        warmupFence?.let { fence ->
            val status = fence.wait(Fence.Mode.DONT_FLUSH, 0L)
            if (status == Fence.FenceStatus.TIMEOUT_EXPIRED) return
            releaseWarmupFence()
            if (status == Fence.FenceStatus.ERROR) {
                Log.w("SherdilTrial", "Warmup fence failed, starting from the next accepted frame")
            }
            warmedUp = true
        }
        if (!renderer.beginFrame(chain, frameTimeNanos)) return
        val firstActiveFrame = warmedUp && !clock.running
        if (warmedUp) clock.advance(frameTimeNanos)
        content.update(frameTimeNanos, clock.elapsedNanos, clock.ticks, firstActiveFrame)
        if (++updates == 1L) Log.i("SherdilTrial", "scene=${content.id} update count=$updates")
        content.draw(renderer, view)
        if (++draws == 1L) Log.i("SherdilTrial", "scene=${content.id} draw count=$draws")
        renderer.endFrame()
        trace?.record(draws, frameTimeNanos)
        if (!warmedUp) {
            // Submit one static frame and keep cold shader compilation outside active time.
            warmupFence = engine.createFence()
            engine.flush()
        }
    }

    private fun releaseWarmupFence() {
        warmupFence?.let { engine.destroyFence(it) }
        warmupFence = null
    }

    fun destroy() {
        releaseWarmupFence()
        engine.destroyRenderer(renderer)
        engine.destroyView(view)
        content.close(engine, scene)
        Log.i("SherdilTrial", "scene=${content.id} close updates=$updates draws=$draws")
        engine.destroyCameraComponent(cameraId)
        engine.entityManager.destroy(cameraId)
        buffers.finish(content.id)
        trace?.export()
    }
}
