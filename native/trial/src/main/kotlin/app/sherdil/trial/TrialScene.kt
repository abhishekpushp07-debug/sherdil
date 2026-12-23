package app.sherdil.trial

import android.util.Log
import com.google.android.filament.Engine
import com.google.android.filament.Renderer
import com.google.android.filament.Scene
import com.google.android.filament.View

internal interface TrialScene : TrialTouch.Sink {
    val id: String
    fun open(engine: Engine, assets: TrialAssets, buffers: TrialBuffers): Scene = engine.createScene()
    override fun touch(action: TrialTouch.Action, pointerId: Int, x: Int, y: Int) {
        if (action == TrialTouch.Action.DOWN) {
            Log.i("SherdilTrial", "scene=$id touch down pointer=$pointerId x=$x y=$y")
        }
    }
    fun update(frameTimeNanos: Long, elapsedNanos: Long, ticks: Long, firstActiveFrame: Boolean) = Unit
    fun draw(renderer: Renderer, view: View) = renderer.render(view)
    fun close(engine: Engine, scene: Scene) = engine.destroyScene(scene)
}

internal object EmptyScene : TrialScene {
    override val id = "empty"
}

internal class TriangleScene : TrialScene {
    private companion object {
        const val TURN_NANOS = 8_000_000_000L
    }

    override val id = "triangle"
    private lateinit var triangle: Triangle
    private lateinit var corners: CornerTexture
    private var previousNanos = 0L

    override fun open(engine: Engine, assets: TrialAssets, buffers: TrialBuffers): Scene {
        val scene = engine.createScene()
        triangle = Triangle(engine, scene, assets, buffers)
        corners = CornerTexture(engine, scene, assets, buffers)
        return scene
    }

    override fun update(frameTimeNanos: Long, elapsedNanos: Long, ticks: Long, firstActiveFrame: Boolean) {
        val degrees = (360.0 * (elapsedNanos % TURN_NANOS) / TURN_NANOS).toFloat()
        triangle.rotateClockwise(degrees)
        if (firstActiveFrame || (previousNanos < TURN_NANOS && elapsedNanos >= TURN_NANOS)) {
            Log.i("SherdilTrial", "rotation frameNs=$frameTimeNanos activeNs=$elapsedNanos " +
                "degrees=$degrees ticks=$ticks")
        }
        previousNanos = elapsedNanos
    }

    override fun close(engine: Engine, scene: Scene) {
        corners.destroy()
        triangle.destroy()
        engine.destroyScene(scene)
    }
}
