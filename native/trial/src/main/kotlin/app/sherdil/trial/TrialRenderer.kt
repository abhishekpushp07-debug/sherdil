package app.sherdil.trial

import android.content.res.AssetManager
import android.util.Log
import com.google.android.filament.Camera
import com.google.android.filament.Engine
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
    private var previousFrameNanos = -1L
    private var elapsedNanos = 0L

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
        view.viewport = Viewport(0, 0, width, height)
        val shortSide = minOf(width, height).toDouble()
        val x = width / shortSide
        val y = height / shortSide
        camera.setProjection(Camera.Projection.ORTHO, -x, x, -y, y, 0.1, 10.0)
    }

    fun pause() {
        // Keep the last visible angle and discard the gap before the next accepted frame.
        previousFrameNanos = -1L
    }

    fun draw(chain: SwapChain, frameTimeNanos: Long) {
        if (!renderer.beginFrame(chain, frameTimeNanos)) return
        val firstFrame = previousFrameNanos < 0L
        val before = elapsedNanos
        if (!firstFrame) elapsedNanos += frameTimeNanos - previousFrameNanos
        previousFrameNanos = frameTimeNanos

        val degrees = (360.0 * (elapsedNanos % TURN_NANOS) / TURN_NANOS).toFloat()
        triangle.rotateClockwise(degrees)
        renderer.render(view)
        renderer.endFrame()
        if (firstFrame || (before < TURN_NANOS && elapsedNanos >= TURN_NANOS)) {
            Log.i("SherdilTrial", "rotation frameNs=$frameTimeNanos activeNs=$elapsedNanos degrees=$degrees")
        }
    }

    fun destroy() {
        engine.destroyRenderer(renderer)
        engine.destroyView(view)
        triangle.destroy()
        engine.destroyScene(scene)
        engine.destroyCameraComponent(cameraId)
        engine.entityManager.destroy(cameraId)
    }
}
