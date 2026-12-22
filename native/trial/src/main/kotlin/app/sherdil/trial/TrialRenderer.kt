package app.sherdil.trial

import com.google.android.filament.Engine
import com.google.android.filament.Renderer
import com.google.android.filament.SwapChain
import com.google.android.filament.View
import com.google.android.filament.Viewport

internal class TrialRenderer(private val engine: Engine) {
    private val renderer = engine.createRenderer()
    private val scene = engine.createScene()
    private val cameraId = engine.entityManager.create()
    private val view = engine.createView()

    init {
        // Raw RGBA for the default non-sRGB swap chain.
        renderer.clearOptions = Renderer.ClearOptions().apply {
            clear = true
            clearColor = floatArrayOf(12f / 255f, 28f / 255f, 44f / 255f, 1f)
        }
        view.scene = scene
        view.camera = engine.createCamera(cameraId)
        view.isPostProcessingEnabled = false
        view.dithering = View.Dithering.NONE
    }

    fun resize(width: Int, height: Int) {
        view.viewport = Viewport(0, 0, width, height)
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
        engine.destroyScene(scene)
        engine.destroyCameraComponent(cameraId)
        engine.entityManager.destroy(cameraId)
    }
}
