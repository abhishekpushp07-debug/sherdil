package app.sherdil.trial

import android.content.res.AssetManager
import android.opengl.Matrix
import com.google.android.filament.Box
import com.google.android.filament.Engine
import com.google.android.filament.IndexBuffer
import com.google.android.filament.Material
import com.google.android.filament.RenderableManager
import com.google.android.filament.Scene
import com.google.android.filament.VertexBuffer
import com.google.android.filament.VertexBuffer.AttributeType
import com.google.android.filament.VertexBuffer.VertexAttribute
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

internal class Triangle(private val engine: Engine, private val scene: Scene, assets: AssetManager) {
    private companion object {
        const val RING_SEGMENTS = 192
        const val INNER_RADIUS = 0.834f
        const val OUTER_RADIUS = 0.846f
        const val VERTEX_COUNT = 3 + RING_SEGMENTS * 2
        const val INDEX_COUNT = 3 + RING_SEGMENTS * 6
    }

    private val material = assets.open("materials/triangle.filamat").use {
        val bytes = it.readBytes()
        val payload = buffer(bytes.size).apply { put(bytes); flip() }
        Material.Builder().payload(payload, bytes.size).build(engine)
    }
    private val instance = material.createInstance()
    private val vertices = VertexBuffer.Builder()
        .vertexCount(VERTEX_COUNT)
        .bufferCount(1)
        .attribute(VertexAttribute.POSITION, 0, AttributeType.FLOAT3, 0, 16)
        .attribute(VertexAttribute.COLOR, 0, AttributeType.UBYTE4, 12, 16)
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
        val radius = 0.72f
        val halfWidth = radius * sqrt(3f) / 2f
        vertices.setBufferAt(engine, 0, buffer(VERTEX_COUNT * 16).apply {
            vertex(0f, radius, 255, 0, 0)
            vertex(-halfWidth, -radius / 2f, 0, 255, 0)
            vertex(halfWidth, -radius / 2f, 0, 0, 255)
            repeat(RING_SEGMENTS) { i ->
                val angle = 2.0 * PI * i / RING_SEGMENTS
                val x = cos(angle).toFloat()
                val y = sin(angle).toFloat()
                vertex(x * INNER_RADIUS, y * INNER_RADIUS, 112, 174, 202)
                vertex(x * OUTER_RADIUS, y * OUTER_RADIUS, 112, 174, 202)
            }
            flip()
        })
        indices.setBuffer(engine, buffer(INDEX_COUNT * Short.SIZE_BYTES).apply {
            putShort(0).putShort(1).putShort(2)
            repeat(RING_SEGMENTS) { i ->
                val inner = 3 + 2 * i
                val next = 3 + 2 * ((i + 1) % RING_SEGMENTS)
                putShort(inner.toShort()).putShort((inner + 1).toShort()).putShort((next + 1).toShort())
                putShort(inner.toShort()).putShort((next + 1).toShort()).putShort(next.toShort())
            }
            flip()
        })
        // Separate transforms keep the reference circle still while the triangle rotates.
        addGeometry(entity, 0, 3, radius)
        addGeometry(ring, 3, INDEX_COUNT - 3, OUTER_RADIUS)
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

    private fun buffer(size: Int) = ByteBuffer.allocateDirect(size).order(ByteOrder.nativeOrder())

    private fun ByteBuffer.vertex(x: Float, y: Float, red: Int, green: Int, blue: Int) {
        putFloat(x).putFloat(y).putFloat(0f)
        put(red.toByte()).put(green.toByte()).put(blue.toByte()).put(255.toByte())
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
        engine.destroyIndexBuffer(indices)
        engine.destroyVertexBuffer(vertices)
        engine.destroyMaterialInstance(instance)
        engine.destroyMaterial(material)
    }
}
