package app.sherdil.trial

import android.opengl.Matrix
import android.util.Log
import com.google.android.filament.Box
import com.google.android.filament.Engine
import com.google.android.filament.IndexBuffer
import com.google.android.filament.Material
import com.google.android.filament.RenderableManager
import com.google.android.filament.Scene
import com.google.android.filament.VertexBuffer
import com.google.android.filament.VertexBuffer.AttributeType
import com.google.android.filament.VertexBuffer.VertexAttribute

internal class Triangle(
    private val engine: Engine,
    private val scene: Scene,
    assets: TrialAssets,
    private val buffers: TrialBuffers,
) {
    private companion object {
        // tools/pack_triangle.py writes the vertex block followed by unsigned short indices.
        const val VERTEX_COUNT = 387
        const val INDEX_COUNT = 1155
        const val STRIDE = 16
        const val VERTEX_BYTES = VERTEX_COUNT * STRIDE
        const val INDEX_BYTES = INDEX_COUNT * Short.SIZE_BYTES
    }

    private val material = assets.triangleMaterial.let { bytes ->
        Material.Builder().payload(bytes.uploadBuffer(), bytes.size).build(engine)
    }
    private val instance = material.createInstance()
    private val vertices = VertexBuffer.Builder()
        .vertexCount(VERTEX_COUNT)
        .bufferCount(1)
        .attribute(VertexAttribute.POSITION, 0, AttributeType.FLOAT3, 0, STRIDE)
        .attribute(VertexAttribute.COLOR, 0, AttributeType.UBYTE4, 12, STRIDE)
        .normalized(VertexAttribute.COLOR)
        .build(engine)
    private val indices = IndexBuffer.Builder()
        .indexCount(INDEX_COUNT)
        .bufferType(IndexBuffer.Builder.IndexType.USHORT)
        .build(engine)
    private val entity = engine.entityManager.create()
    private val ring = engine.entityManager.create()
    private val transforms = engine.transformManager
    private val model = FloatArray(16)

    init {
        buffers.register(vertices, indices)
        val mesh = assets.mesh
        Log.i("SherdilTrial", "mesh ${TrialAssets.MESH} bytes=${mesh.size}")
        vertices.setBufferAt(engine, 0, mesh.uploadBuffer(0, VERTEX_BYTES))
        indices.setBuffer(engine, mesh.uploadBuffer(VERTEX_BYTES, INDEX_BYTES))
        // Separate transforms keep the reference circle still while the triangle rotates.
        addGeometry(entity, 0, 3, 0.72f)
        addGeometry(ring, 3, INDEX_COUNT - 3, 0.846f)
    }

    private fun addGeometry(id: Int, offset: Int, count: Int, radius: Float) {
        RenderableManager.Builder(1)
            .boundingBox(Box(0f, 0f, 0f, radius, radius, 0.01f))
            .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, vertices, indices, offset, count)
            .material(0, instance)
            .castShadows(false)
            .receiveShadows(false)
            .build(engine, id)
        scene.addEntity(id)
    }

    fun rotateClockwise(degrees: Float) {
        Matrix.setRotateM(model, 0, -degrees, 0f, 0f, 1f)
        transforms.setTransform(transforms.getInstance(entity), model)
    }

    private fun removeGeometry(id: Int) {
        scene.removeEntity(id)
        engine.destroyEntity(id)
        engine.entityManager.destroy(id)
    }

    fun destroy() {
        removeGeometry(ring)
        removeGeometry(entity)
        buffers.release(vertices, indices)
        engine.destroyMaterialInstance(instance)
        engine.destroyMaterial(material)
    }
}
