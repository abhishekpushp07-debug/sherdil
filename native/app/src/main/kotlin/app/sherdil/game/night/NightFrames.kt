package app.sherdil.game.night

/** A second display callback for an unchanged world can reuse the front buffer.
 * Keep the previous key until the replacement actually reaches the renderer.
 */
internal class NightFrames {
    private var run = -1
    private var tick = -1L
    private var camera = -1L

    fun changed(run: Int, tick: Long, camera: Long) =
        this.run != run || this.tick != tick || this.camera != camera

    fun presented(run: Int, tick: Long, camera: Long) {
        this.run = run
        this.tick = tick
        this.camera = camera
    }

    fun reset() { run = -1 }
}
