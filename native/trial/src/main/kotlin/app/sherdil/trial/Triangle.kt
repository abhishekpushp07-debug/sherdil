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
import kotlin.math.sqrt

internal class Triangle(private val engine: Engine, private val scene: Scene, assets: AssetManager) {
    private val material = assets.open("materials/triangle.filamat").use {
        val bytes = it.readBytes()
        val payload = buffer(bytes.size).apply { put(bytes); flip() }
        Material.Builder().payload(payload, bytes.size).build(engine)
    }
    private val instance = material.createInstance()
    private val vertices = VertexBuffer.Builder()
        .vertexCount(3)
        .bufferCount(1)
        .attribute(VertexAttribute.POSITION, 0, AttributeType.FLOAT3, 0, 16)
        .attribute(VertexAttribute.COLOR, 0, AttributeType.UBYTE4, 12, 16)
        .normalized(VertexAttribute.COLOR)
        .build(engine)
    private val indices = IndexBuffer.Builder()
        .indexCount(3)
        .bufferType(IndexBuffer.Builder.IndexType.USHORT)
        .build(engine)
    private val entity = engine.entityManager.create()
    private val transforms = engine.transformManager
    private val model = FloatArray(16)

    init {
        val radius = 0.72f
        val halfWidth = radius * sqrt(3f) / 2f
        vertices.setBufferAt(engine, 0, buffer(3 * 16).apply {
            vertex(0f, radius, 255, 0, 0)
            vertex(-halfWidth, -radius / 2f, 0, 255, 0)
            vertex(halfWidth, -radius / 2f, 0, 0, 255)
            flip()
        })
        indices.setBuffer(engine, buffer(3 * Short.SIZE_BYTES).apply {
            putShort(0).putShort(1).putShort(2)
            flip()
        })
        RenderableManager.Builder(1)
            .boundingBox(Box(0f, radius / 4f, 0f, halfWidth, 0.75f * radius, 0.01f))
            .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, vertices, indices)
            .material(0, instance)
            .castShadows(false)
            .receiveShadows(false)
            .build(engine, entity)
        scene.addEntity(entity)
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

    fun destroy() {
        scene.removeEntity(entity)
        engine.destroyEntity(entity)
        engine.entityManager.destroy(entity)
        engine.destroyIndexBuffer(indices)
        engine.destroyVertexBuffer(vertices)
        engine.destroyMaterialInstance(instance)
        engine.destroyMaterial(material)
    }
}
