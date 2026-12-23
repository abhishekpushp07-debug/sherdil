package app.sherdil.game.expedition

import android.util.Log
import android.view.Surface
import com.google.android.filament.*
import com.google.android.filament.VertexBuffer.AttributeType
import com.google.android.filament.VertexBuffer.VertexAttribute
import kotlin.math.*

/** Driver and JNI initialization can fail even on a device advertising GLES 3. */
internal inline fun <T> tryGraphics(open: () -> T): Result<T> = try {
    Result.success(open())
} catch (error: RuntimeException) {
    Result.failure(error)
} catch (error: LinkageError) {
    Result.failure(error)
}

/** Owns GPU objects only for the lifetime of the expedition. Called from the UI thread. */
internal class ValleyRenderer(data: ValleyData) {
    private val releases = ArrayDeque<() -> Unit>()
    private val engine = own(Engine.create(Engine.Backend.OPENGL), Engine::destroy)
    private val renderer: Renderer
    private val view: View
    private val camera: Camera
    private val floor = data.floor
    private var output: SwapChain? = null

    init {
        try {
            val scene = own(engine.createScene(), engine::destroyScene)
            camera = engine.createCamera(entity())
            view = own(engine.createView(), engine::destroyView)
            renderer = own(engine.createRenderer(), engine::destroyRenderer)
            view.scene = scene
            view.camera = camera
            view.isPostProcessingEnabled = false
            view.dithering = View.Dithering.NONE
            val material = Material.Builder().payload(data.material, data.material.remaining()).build(engine)
            own(material, engine::destroyMaterial)
            val textures = data.maps.map(::upload)
            val instance = own(material.createInstance(), engine::destroyMaterialInstance)
            bindTextures(data.maps, textures, instance)
            data.meshes.forEach { addMesh(it, scene, instance) }
        } catch (error: Throwable) {
            destroy()
            throw error
        }
    }

    // Register each allocation before the next operation can fail. Normal exit and a partial
    // startup unwind in the same order, down to the engine and its rendering thread.
    private fun <T> own(resource: T, release: (T) -> Unit): T {
        releases.addFirst { release(resource) }
        return resource
    }

    private fun entity() = own(engine.entityManager.create()) { id ->
        engine.destroyEntity(id) // Removes all components, including a camera if present.
        engine.entityManager.destroy(id)
    }

    private fun upload(map: SurfaceTexture): Texture {
        val levels = Integer.SIZE - Integer.numberOfLeadingZeros(max(map.width, map.height))
        val texture = Texture.Builder().width(map.width).height(map.height).levels(levels)
            .sampler(Texture.Sampler.SAMPLER_2D)
            .usage(Texture.Usage.DEFAULT or Texture.Usage.GEN_MIPMAPPABLE)
            .format(if (map.mono) Texture.InternalFormat.R8 else Texture.InternalFormat.RGBA8)
            .build(engine)
        own(texture, engine::destroyTexture)
        val fmt = if (map.mono) Texture.Format.R else Texture.Format.RGBA
        texture.setImage(engine, 0, Texture.PixelBufferDescriptor(map.pixels, fmt, Texture.Type.UBYTE))
        texture.generateMipmaps(engine)
        return texture
    }

    private fun bindTextures(maps: List<SurfaceTexture>, textures: List<Texture>, instance: MaterialInstance) {
        maps.forEachIndexed { index, map ->
            val wrap = when (map.name) {
                "bough", "canopy", "trailLight", "spruce", "sedge" -> TextureSampler.WrapMode.CLAMP_TO_EDGE
                else -> TextureSampler.WrapMode.REPEAT
            }
            val sampler = TextureSampler(TextureSampler.MinFilter.LINEAR_MIPMAP_LINEAR,
                TextureSampler.MagFilter.LINEAR, wrap)
            if (map.name == "gravel" || map.name == "meadow") sampler.anisotropy = 4f
            instance.setParameter(map.name, textures[index], sampler)
        }
    }

    private fun addMesh(data: Batch, scene: Scene, instance: MaterialInstance) {
        val vertices = VertexBuffer.Builder().vertexCount(data.count).bufferCount(1)
            .attribute(VertexAttribute.POSITION, 0, AttributeType.FLOAT3, 0, 20)
            .attribute(VertexAttribute.COLOR, 0, AttributeType.UBYTE4, 12, 20)
            .attribute(VertexAttribute.UV0, 0, AttributeType.USHORT2, 16, 20)
            .normalized(VertexAttribute.UV0).normalized(VertexAttribute.COLOR).build(engine)
        own(vertices, engine::destroyVertexBuffer)
        val indices = IndexBuffer.Builder().indexCount(data.indexCount)
            .bufferType(IndexBuffer.Builder.IndexType.USHORT).build(engine)
        own(indices, engine::destroyIndexBuffer)
        vertices.setBufferAt(engine, 0, data.vertices)
        indices.setBuffer(engine, data.indices)
        val id = entity()
        val b = data.bounds
        RenderableManager.Builder(1)
            .boundingBox(Box(b[0], b[1], b[2], b[3], b[4], b[5]))
            .culling(true)
            .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, vertices, indices)
            .material(0, instance).castShadows(false).receiveShadows(false)
            .build(engine, id)
        scene.addEntity(id)
        releases.addFirst { scene.removeEntity(id) }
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
        val chain = output ?: return
        output = null
        engine.destroySwapChain(chain)
        engine.flushAndWait()
    }

    fun destroy() {
        if (output != null) releases.addFirst(::disconnect)
        while (releases.isNotEmpty()) {
            tryGraphics(releases.removeFirst()).onFailure {
                Log.w("SherdilValley", "Cannot release graphics resource", it)
            }
        }
    }
}
