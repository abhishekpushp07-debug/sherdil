package app.sherdil.trial

import android.content.res.AssetManager
import com.google.android.filament.Camera
import com.google.android.filament.Engine
import com.google.android.filament.Renderer
import com.google.android.filament.SwapChain
import com.google.android.filament.View
import com.google.android.filament.Viewport

internal class TrialRenderer(private val engine: Engine, assets: AssetManager) {
    private val renderer = engine.createRenderer()
    private val scene = engine.createScene()
    private val cameraId = engine.entityManager.create()
    private val camera = engine.createCamera(cameraId)
    private val view = engine.createView()
    private val triangle = Triangle(engine, scene, assets)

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

    fun draw(chain: SwapChain, frameTimeNanos: Long) {
        if (renderer.beginFrame(chain, frameTimeNanos)) {
            renderer.render(view)
            renderer.endFrame()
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
