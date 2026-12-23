package app.sherdil.game.expedition

import android.view.Surface
import com.google.android.filament.*
import com.google.android.filament.VertexBuffer.AttributeType
import com.google.android.filament.VertexBuffer.VertexAttribute
import kotlin.math.*

/** Owns GPU objects only for the lifetime of the expedition. Called from the UI thread. */
internal class ValleyRenderer(data: ValleyData) {
    private val engine = Engine.create(Engine.Backend.OPENGL)
    private val scene = engine.createScene()
    private val renderer = engine.createRenderer()
    private val view = engine.createView()
    private val cameraEntity = engine.entityManager.create()
    private val camera = engine.createCamera(cameraEntity)
    private val floor = data.floor
    private val material = Material.Builder().payload(data.material, data.material.remaining()).build(engine)
    private val instance = material.createInstance()
    private val texture = Texture.Builder().width(256).height(256).levels(9)
        .sampler(Texture.Sampler.SAMPLER_2D).format(Texture.InternalFormat.R8).build(engine)
    private var output: SwapChain? = null
    private val draws: List<Draw>

    init {
        view.scene = scene
        view.camera = camera
        view.isPostProcessingEnabled = false
        view.dithering = View.Dithering.NONE
        texture.setImage(engine, 0, Texture.PixelBufferDescriptor(data.grain, Texture.Format.R, Texture.Type.UBYTE))
        texture.generateMipmaps(engine)
        instance.setParameter("grain", texture, TextureSampler(
            TextureSampler.MinFilter.LINEAR_MIPMAP_LINEAR, TextureSampler.MagFilter.LINEAR,
            TextureSampler.WrapMode.REPEAT
        ))
        draws = data.meshes.map { Draw(it) }
    }

    private inner class Draw(data: Batch) {
        private val id = engine.entityManager.create()
        private val vertices = VertexBuffer.Builder().vertexCount(data.count).bufferCount(1)
            .attribute(VertexAttribute.POSITION, 0, AttributeType.FLOAT3, 0, 16)
            .attribute(VertexAttribute.COLOR, 0, AttributeType.UBYTE4, 12, 16)
            .normalized(VertexAttribute.COLOR).build(engine)
        private val indices = IndexBuffer.Builder().indexCount(data.indexCount)
            .bufferType(IndexBuffer.Builder.IndexType.USHORT).build(engine)

        init {
            vertices.setBufferAt(engine, 0, data.vertices)
            indices.setBuffer(engine, data.indices)
            RenderableManager.Builder(1)
                .boundingBox(Box(80f, 0f, 110f, 621f, 621f, 621f))
                .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, vertices, indices)
                .material(0, instance).castShadows(false).receiveShadows(false)
                .build(engine, id)
            scene.addEntity(id)
        }

        fun release() {
            scene.removeEntity(id)
            engine.destroyEntity(id)
            engine.entityManager.destroy(id)
            engine.destroyVertexBuffer(vertices)
            engine.destroyIndexBuffer(indices)
        }
    }

    fun connect(surface: Surface) {
        check(output == null)
        output = engine.createSwapChain(surface)
    }

    fun resize(width: Int, height: Int) {
        view.viewport = Viewport(0, 0, width, height)
        val lens = framing(width, height)
        camera.setProjection(lens.degrees, lens.aspect, 0.15, 1450.0, Camera.Fov.VERTICAL)
    }

    fun draw(walk: Walk, frameTime: Long): Boolean {
        val chain = output ?: return false
        if (!renderer.beginFrame(chain, frameTime)) return false
        val yaw = Math.toRadians(walk.yaw)
        val pitch = Math.toRadians(walk.pitch)
        val x = walk.x
        val z = walk.z
        val eye = floor.height(x, z) + 1.72
        camera.lookAt(x, eye, z, x + sin(yaw) * cos(pitch), eye + sin(pitch),
            z - cos(yaw) * cos(pitch), 0.0, 1.0, 0.0)
        renderer.render(view)
        renderer.endFrame()
        return true
    }

    fun disconnect() {
        output?.let {
            engine.destroySwapChain(it)
            engine.flushAndWait()
        }
        output = null
    }

    fun destroy() {
        disconnect()
        engine.destroyRenderer(renderer)
        engine.destroyView(view)
        draws.forEach { it.release() }
        engine.destroyMaterialInstance(instance)
        engine.destroyTexture(texture)
        engine.destroyMaterial(material)
        engine.destroyCameraComponent(cameraEntity)
        engine.entityManager.destroy(cameraEntity)
        engine.destroyScene(scene)
        engine.destroy()
    }
}
