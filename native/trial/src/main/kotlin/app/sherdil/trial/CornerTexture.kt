package app.sherdil.trial

import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.android.filament.Box
import com.google.android.filament.Engine
import com.google.android.filament.IndexBuffer
import com.google.android.filament.Material
import com.google.android.filament.RenderableManager
import com.google.android.filament.Scene
import com.google.android.filament.Texture
import com.google.android.filament.TextureSampler
import com.google.android.filament.VertexBuffer
import com.google.android.filament.VertexBuffer.AttributeType
import com.google.android.filament.VertexBuffer.VertexAttribute
import java.nio.ByteBuffer
import java.nio.ByteOrder

internal class CornerTexture(
    private val engine: Engine,
    private val scene: Scene,
    assets: TrialAssets,
    private val buffers: TrialBuffers,
) {
    private companion object {
        const val STRIDE = 20
    }

    private val material = assets.cornersMaterial.let { bytes ->
        Material.Builder().payload(bytes.uploadBuffer(), bytes.size).build(engine)
    }
    private val instance = material.createInstance()
    private val texture = Texture.Builder()
        .width(2).height(2).levels(1)
        .sampler(Texture.Sampler.SAMPLER_2D)
        .format(Texture.InternalFormat.RGBA8)
        .build(engine)
    private val vertices = VertexBuffer.Builder()
        .vertexCount(4)
        .bufferCount(1)
        .attribute(VertexAttribute.POSITION, 0, AttributeType.FLOAT3, 0, STRIDE)
        .attribute(VertexAttribute.UV0, 0, AttributeType.FLOAT2, 12, STRIDE)
        .build(engine)
    private val indices = IndexBuffer.Builder()
        .indexCount(6)
        .bufferType(IndexBuffer.Builder.IndexType.USHORT)
        .build(engine)
    private val entity = engine.entityManager.create()

    init {
        buffers.register(vertices, indices)
        val pixels = assets.pixels.uploadBuffer()
        val count = pixels.remaining()
        val upload = Texture.PixelBufferDescriptor(pixels, Texture.Format.RGBA, Texture.Type.UBYTE)
        upload.setCallback(Handler(Looper.getMainLooper())) {
            Log.i("SherdilTrial", "texture ${TrialAssets.IMAGE} upload released bytes=$count")
        }
        texture.setImage(engine, 0, upload)
        instance.setParameter("corners", texture, TextureSampler(
            TextureSampler.MinFilter.NEAREST, TextureSampler.MagFilter.NEAREST, TextureSampler.WrapMode.CLAMP_TO_EDGE
        ))

        // The first row in the asset is the top row. The material keeps UVs unchanged.
        vertices.setBufferAt(engine, 0, ByteBuffer.allocateDirect(4 * STRIDE).order(ByteOrder.nativeOrder()).apply {
            vertex(0.68f, 0.92f, 0f, 0f)
            vertex(0.68f, 0.68f, 0f, 1f)
            vertex(0.92f, 0.68f, 1f, 1f)
            vertex(0.92f, 0.92f, 1f, 0f)
            flip()
        })
        indices.setBuffer(engine, ByteBuffer.allocateDirect(6 * Short.SIZE_BYTES).order(ByteOrder.nativeOrder()).apply {
            putShort(0).putShort(1).putShort(2)
            putShort(0).putShort(2).putShort(3)
            flip()
        })
        RenderableManager.Builder(1)
            .boundingBox(Box(0.8f, 0.8f, 0f, 0.12f, 0.12f, 0.01f))
            .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, vertices, indices)
            .material(0, instance)
            .castShadows(false)
            .receiveShadows(false)
            .build(engine, entity)
        scene.addEntity(entity)
    }

    private fun ByteBuffer.vertex(x: Float, y: Float, u: Float, v: Float) {
        putFloat(x).putFloat(y).putFloat(0f).putFloat(u).putFloat(v)
    }

    fun destroy() {
        scene.removeEntity(entity)
        engine.destroyEntity(entity)
        engine.entityManager.destroy(entity)
        buffers.release(vertices, indices)
        engine.destroyMaterialInstance(instance)
        engine.destroyTexture(texture)
        engine.destroyMaterial(material)
    }
}
