package app.sherdil.trial

import android.content.res.AssetManager
import android.util.Log
import com.google.android.filament.Camera
import com.google.android.filament.Engine
import com.google.android.filament.Fence
import com.google.android.filament.Renderer
import com.google.android.filament.SwapChain
import com.google.android.filament.View
import com.google.android.filament.Viewport

internal class TrialRenderer(private val engine: Engine, assets: AssetManager) {
    private companion object {
        const val TURN_NANOS = 8_000_000_000L
    }

    private val renderer = engine.createRenderer()
    private val scene = engine.createScene()
    private val cameraId = engine.entityManager.create()
    private val camera = engine.createCamera(cameraId)
    private val view = engine.createView()
    private val triangle = Triangle(engine, scene, assets)
    private val corners = CornerTexture(engine, scene, assets)
    private val clock = TrialClock()
    private var warmupFence: Fence? = null
    private var warmedUp = false

    init {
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
        view.viewport = Viewport(0, 0, width, height)
        val shortSide = minOf(width, height).toDouble()
        val x = width / shortSide
        val y = height / shortSide
        camera.setProjection(Camera.Projection.ORTHO, -x, x, -y, y, 0.1, 10.0)
        Log.i("SherdilTrial", "viewport width=$width height=$height engineId=${System.identityHashCode(engine)}")
    }

    fun pause() = clock.pause()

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
        val firstFrame = !clock.running
        val before = clock.elapsedNanos
        if (warmedUp) clock.advance(frameTimeNanos)
        val elapsedNanos = clock.elapsedNanos
        val degrees = (360.0 * (elapsedNanos % TURN_NANOS) / TURN_NANOS).toFloat()
        triangle.rotateClockwise(degrees)
        renderer.render(view)
        renderer.endFrame()
        if (!warmedUp) {
            // Submit one static frame and keep cold shader compilation outside active time.
            warmupFence = engine.createFence()
            engine.flush()
            return
        }
        if (firstFrame || (before < TURN_NANOS && elapsedNanos >= TURN_NANOS)) {
            Log.i("SherdilTrial", "rotation frameNs=$frameTimeNanos activeNs=$elapsedNanos " +
                "degrees=$degrees ticks=${clock.ticks}")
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
        corners.destroy()
        triangle.destroy()
        engine.destroyScene(scene)
        engine.destroyCameraComponent(cameraId)
        engine.entityManager.destroy(cameraId)
    }
}
