package app.sherdil.trial

import android.util.Log
import com.google.android.filament.Engine
import com.google.android.filament.Fence
import com.google.android.filament.IndexBuffer
import com.google.android.filament.VertexBuffer

internal class TrialBuffers(private val engine: Engine) {
    private val vertices = mutableSetOf<VertexBuffer>()
    private val indices = mutableSetOf<IndexBuffer>()
    private var pairs = 0

    fun register(vertex: VertexBuffer, index: IndexBuffer) {
        check(engine.isValidVertexBuffer(vertex) && engine.isValidIndexBuffer(index))
        check(vertices.add(vertex) && indices.add(index)) { "Duplicate trial buffer" }
        pairs++
    }

    fun release(vertex: VertexBuffer, index: IndexBuffer) {
        check(vertex in vertices && index in indices) { "Unowned trial buffer" }
        // Filament checks each native destroy and then invalidates the Java handle.
        engine.destroyIndexBuffer(index)
        indices.remove(index)
        engine.destroyVertexBuffer(vertex)
        vertices.remove(vertex)
    }

    fun finish(sceneId: String) {
        val flushed = engine.flushAndWait(Fence.WAIT_FOR_EVER)
        Log.i("SherdilTrial", "buffers scene=$sceneId engineId=${System.identityHashCode(engine)} " +
            "pairs=$pairs pendingVertex=${vertices.size} pendingIndex=${indices.size} flushed=$flushed")
        check(flushed && vertices.isEmpty() && indices.isEmpty()) { "Incomplete trial buffer teardown" }
    }
}
