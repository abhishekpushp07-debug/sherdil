package app.sherdil.game.expedition

import android.os.Handler
import android.os.Looper
import app.sherdil.firstnight.NightView
import app.sherdil.game.night.ChaseCamera
import app.sherdil.game.night.NightBursts
import app.sherdil.game.night.ShotLens
import app.sherdil.game.night.NightSession
import app.sherdil.game.night.ShotMesh
import app.sherdil.rules.Status
import com.google.android.filament.*
import com.google.android.filament.VertexBuffer.AttributeType
import com.google.android.filament.VertexBuffer.VertexAttribute
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** One depth-tested draw shared by gunfire and the mission flare. */
internal class ShotLayer(
    private val engine: Engine,
    scene: Scene,
    payload: ByteBuffer,
    entity: () -> Int,
    release: (() -> Unit) -> Unit,
) {
    private val mesh = ShotMesh()
    private val vertices: VertexBuffer
    private val indices: IndexBuffer
    private val draw: Int
    private var shown = false
    private var count = 0
    private val handler = Handler(Looper.getMainLooper())

    // JNI holds the buffer until its callback. Bound memory even if a phone falls behind.
    private class Upload : Runnable {
        val bytes = ByteBuffer.allocateDirect(ShotMesh.QUADS * 4 * ShotMesh.STRIDE).order(ByteOrder.nativeOrder())
        var busy = false
        override fun run() { busy = false }
    }
    private val uploads = Array(3) { Upload() }

    init {
        val material = Material.Builder().payload(payload, payload.remaining()).build(engine)
        release { engine.destroyMaterial(material) }
        val instance = material.createInstance()
        release { engine.destroyMaterialInstance(instance) }
        vertices = VertexBuffer.Builder().vertexCount(ShotMesh.QUADS * 4).bufferCount(1)
            .attribute(VertexAttribute.POSITION, 0, AttributeType.FLOAT3, 0, ShotMesh.STRIDE)
            .attribute(VertexAttribute.COLOR, 0, AttributeType.UBYTE4, 12, ShotMesh.STRIDE)
            .attribute(VertexAttribute.UV0, 0, AttributeType.USHORT2, 16, ShotMesh.STRIDE)
            .normalized(VertexAttribute.COLOR).normalized(VertexAttribute.UV0).build(engine)
        release { engine.destroyVertexBuffer(vertices) }
        indices = IndexBuffer.Builder().indexCount(ShotMesh.QUADS * 6)
            .bufferType(IndexBuffer.Builder.IndexType.USHORT).build(engine)
        release { engine.destroyIndexBuffer(indices) }
        val order = ByteBuffer.allocateDirect(ShotMesh.QUADS * 12).order(ByteOrder.nativeOrder())
        repeat(ShotMesh.QUADS) {
            val base = it * 4
            order.putShort(base.toShort()).putShort((base + 1).toShort()).putShort((base + 2).toShort())
            order.putShort((base + 2).toShort()).putShort((base + 1).toShort()).putShort((base + 3).toShort())
        }
        order.flip()
        indices.setBuffer(engine, order)
        val id = entity()
        RenderableManager.Builder(1)
            .boundingBox(Box(80f, 8f, 110f, 84f, 16f, 114f)).culling(false)
            .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, vertices, indices, 0, 6)
            .material(0, instance).castShadows(false).receiveShadows(false).build(engine, id)
        draw = engine.renderableManager.getInstance(id)
        engine.renderableManager.setLayerMask(draw, 255, 0)
        scene.addEntity(id)
        release { scene.removeEntity(id) }
    }

    private fun show(value: Boolean) {
        if (shown == value) return
        engine.renderableManager.setLayerMask(draw, 255, if (value) 1 else 0)
        shown = value
    }

    fun update(session: NightSession, camera: ChaseCamera) {
        if (session.world.status != Status.PLAYING) return show(false)
        update(session.bursts, camera, session.view)
    }

    fun update(bursts: NightBursts, camera: ShotLens, view: NightView? = null) {
        val effects = bursts.effects
        val cases = bursts.cases
        if (effects.isEmpty() && cases.size == 0 && (view == null || view.flareTicks == 0)) return show(false)
        val upload = uploads.firstOrNull { !it.busy } ?: return show(false)
        val quads = mesh.write(effects, camera, upload.bytes, view, cases)
        if (quads == 0) return show(false)
        upload.busy = true
        vertices.setBufferAt(engine, 0, upload.bytes, 0, upload.bytes.remaining(), handler, upload)
        if (quads != count) {
            engine.renderableManager.setGeometryAt(draw, 0, RenderableManager.PrimitiveType.TRIANGLES,
                vertices, indices, 0, quads * 6)
            count = quads
        }
        show(true)
    }
}
