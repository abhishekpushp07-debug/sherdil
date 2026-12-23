package app.sherdil.game.expedition

import android.os.Handler
import android.os.Looper
import android.util.Log
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import android.view.Surface
import app.sherdil.actors.rig.JOINTS
import app.sherdil.firstnight.ARMOURY_DOOR
import app.sherdil.game.campaign.ChapterRun
import app.sherdil.game.night.ChaseCamera
import app.sherdil.game.night.NightSession
import app.sherdil.game.night.GuardShadows
import app.sherdil.game.night.Sling
import app.sherdil.rules.Slot
import app.sherdil.rules.World
import app.sherdil.rules.Weapon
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
    private val landscape: MaterialInstance
    private var route: RouteLayer? = null
    private val flare: FlarePool
    private var lastSoundTick = -1L
    private var lastSounds: World? = null
    private var ringShown = false
    private class Piece(val id: Long, val instance: Int, var shown: Boolean = true)
    private val pieces = mutableListOf<Piece>()
    private var doorTransform = 0
    private var doorAngle = 0.0
    private val doorMatrix = FloatArray(16)
    private var patrol: Patrol? = null
    private var shots: ShotLayer? = null
    private var output: SwapChain? = null
    private var aspect = 1.0
    private var projection = .0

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
            landscape = instance
            flare = FlarePool { x, z, inverseRadius, strength ->
                instance.setParameter("flare", x, z, inverseRadius, strength)
            }
            instance.setParameter("evening", if (data.operation != 0) data.operation.toFloat()
                else if (data.mission != null) 1f else 0f)
            instance.setParameter("soundRing", 0f, 0f, 0f, 0f)
            instance.setParameter("boots", -500f, -500f)
            instance.setParameter("deckBoots", -500f, -500f)
            bindTextures(data.maps, textures, instance)
            data.meshes.forEach { addMesh(it, scene, instance) }
            if (data.mission != null) {
                patrol = Patrol(data.mission, scene)
                if (data.operation == 0) {
                    patrol!!.update(data.mission.start.session.world)
                } else {
                    route = RouteLayer(engine, scene, instance, ::entity, releases::addFirst, data.escorts)
                }
                if (data.operation == 0 || data.operation in 3..4) {
                    shots = ShotLayer(engine, scene, data.mission.shots, ::entity, releases::addFirst)
                }
            } else {
                // The survey never samples the moving night shadow.
                instance.setParameter("patrolShade", textures.first(), TextureSampler())
            }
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
        val (storage, fmt) = when (map.channels) {
            1 -> Texture.InternalFormat.R8 to Texture.Format.R
            2 -> Texture.InternalFormat.RG8 to Texture.Format.RG
            4 -> Texture.InternalFormat.RGBA8 to Texture.Format.RGBA
            else -> error("Unsupported channel count for ${map.name}")
        }
        val texture = Texture.Builder().width(map.width).height(map.height).levels(levels)
            .sampler(Texture.Sampler.SAMPLER_2D)
            .usage(Texture.Usage.DEFAULT or Texture.Usage.GEN_MIPMAPPABLE)
            .format(storage)
            .build(engine)
        own(texture, engine::destroyTexture)
        texture.setImage(engine, 0, Texture.PixelBufferDescriptor(map.pixels, fmt, Texture.Type.UBYTE))
        texture.generateMipmaps(engine)
        return texture
    }

    private fun bindTextures(maps: List<SurfaceTexture>, textures: List<Texture>, instance: MaterialInstance) {
        maps.forEachIndexed { index, map ->
            val wrap = when (map.name) {
                "bough", "canopy", "trailLight" -> TextureSampler.WrapMode.CLAMP_TO_EDGE
                else -> TextureSampler.WrapMode.REPEAT
            }
            val sampler = TextureSampler(TextureSampler.MinFilter.LINEAR_MIPMAP_LINEAR,
                TextureSampler.MagFilter.LINEAR, wrap)
            if (map.name == "gravel" || map.name == "meadow" || map.name == "snowpack") sampler.anisotropy = 4f
            instance.setParameter(map.name, textures[index], sampler)
            if (map.name == "meadow" && maps.none { it.name == "snowpack" }) {
                instance.setParameter("snowpack", textures[index], sampler)
            }
            if (map.name == "cliff" && maps.none { it.name == "timber" }) {
                instance.setParameter("timber", textures[index], sampler)
                instance.setParameter("masonry", textures[index], sampler)
            }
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
        if (data.coverId != 0L) pieces.add(Piece(data.coverId, engine.renderableManager.getInstance(id)))
        if (data.coverId == ARMOURY_DOOR) {
            val transforms = engine.transformManager
            doorTransform = if (transforms.hasComponent(id)) transforms.getInstance(id) else transforms.create(id)
        }
    }

    private inner class Uniform(mesh: PatrolMesh) {
        val bareCount = mesh.indicesFor(0)
        val vertices = own(VertexBuffer.Builder().vertexCount(mesh.count).bufferCount(1)
            .attribute(VertexAttribute.POSITION, 0, AttributeType.FLOAT3, 0, 28)
            .attribute(VertexAttribute.COLOR, 0, AttributeType.UBYTE4, 12, 28)
            .attribute(VertexAttribute.CUSTOM0, 0, AttributeType.UBYTE4, 16, 28)
            .attribute(VertexAttribute.CUSTOM1, 0, AttributeType.USHORT4, 20, 28)
            .normalized(VertexAttribute.COLOR).normalized(VertexAttribute.CUSTOM0)
            .normalized(VertexAttribute.CUSTOM1).build(engine),
            engine::destroyVertexBuffer)
        val indices = own(IndexBuffer.Builder().indexCount(mesh.indexCount)
            .bufferType(IndexBuffer.Builder.IndexType.USHORT).build(engine), engine::destroyIndexBuffer)
        init {
            vertices.setBufferAt(engine, 0, mesh.vertices)
            indices.setBuffer(engine, mesh.indices)
        }
    }

    private inner class Patrol(data: PatrolAssets, val scene: Scene) {
        private val material = own(Material.Builder().payload(data.material, data.material.remaining()).build(engine),
            engine::destroyMaterial)
        private val handler = Handler(Looper.getMainLooper())
        private val reusable = ArrayDeque<FloatBuffer>()
        private val palettes = ArrayList<Texture>()
        private val shadow = GuardShadows()
        private val masks = ArrayDeque<ByteBuffer>()
        private val shade = own(Texture.Builder().width(GuardShadows.WIDTH).height(GuardShadows.HEIGHT)
            .levels(1).sampler(Texture.Sampler.SAMPLER_2D).format(Texture.InternalFormat.R8)
            .build(engine), engine::destroyTexture)

        init {
            landscape.setParameter("patrolShade", shade, TextureSampler(TextureSampler.MinFilter.LINEAR,
                TextureSampler.MagFilter.LINEAR, TextureSampler.WrapMode.CLAMP_TO_EDGE))
        }

        private val mark = FloatArray(4)
        private var hadMarks = true
        private fun cast() {
            val show = start.session.bursts.bloodEnabled && start.falls.bodies.isNotEmpty()
            if (show || hadMarks) {
                for (i in 0..1) {
                    start.falls.mark(i, show, mark)
                    landscape.setParameter(if (i == 0) "deathMark0" else "deathMark1", mark[0], mark[1], mark[2], mark[3])
                }
                hadMarks = show
            }
            val pixels = shadow.draw(start)
            val guards = shadow.boots
            landscape.setParameter("guardBoots", guards[0], guards[1], guards[2], guards[3])
            val bytes = masks.removeFirstOrNull() ?: ByteBuffer.allocateDirect(pixels.size)
            bytes.clear()
            bytes.put(pixels)
            bytes.flip()
            shade.setImage(engine, 0, Texture.PixelBufferDescriptor(bytes, Texture.Format.R,
                Texture.Type.UBYTE, 1, 0, 0, 0, handler, Runnable { masks.addLast(bytes) }))
        }

        private val nearest = TextureSampler(TextureSampler.MinFilter.NEAREST,
            TextureSampler.MagFilter.NEAREST, TextureSampler.WrapMode.CLAMP_TO_EDGE)
        private val ours = Uniform(data.soldier)
        private val kitCounts = IntArray(4) { data.soldier.indicesFor(it) }
        private var worn = 0
        private val theirs = Uniform(data.sentry)
        private val weapons = data.weapons.mapValues { Uniform(it.value) }
        private val equipped = ArrayList<Weapon>()
        private val start = data.start
        val bursts get() = start.session.bursts
        private val draws = ArrayList<Int>()
        private val seated = FloatArray(16)
        private lateinit var playerCloth: MaterialInstance
        private var movingMagazine = false
        private var movingAction = false
        private var dressingOpacity = 0f
        private var dressingLength = 0f
        private var active = 0
        private var lastTick = -1L
        private var current: World? = null

        // Reuse the hand weapon buffers. A single fixed palette makes both
        // slings rigid so only the small model transforms change each tick.
        private val slingCloth by lazy {
            val joints = own(Texture.Builder().width(4).height(JOINTS + 1).levels(1)
                .sampler(Texture.Sampler.SAMPLER_2D).format(Texture.InternalFormat.RGBA32F)
                .build(engine), engine::destroyTexture)
            val bind = ByteBuffer.allocateDirect(64 * (JOINTS + 1)).order(ByteOrder.nativeOrder()).asFloatBuffer()
            for (i in 0..3) bind.put(JOINTS * 16 + i * 5, 1f)
            joints.setImage(engine, 0, Texture.PixelBufferDescriptor(bind, Texture.Format.RGBA, Texture.Type.FLOAT))
            cloth(joints)
        }
        private val left = Spare(Slot.LONG0)
        private val right = Spare(Slot.LONG1)

        private inner class Spare(slot: Slot) {
            private val sling = Sling(slot)
            private var held: Weapon? = null
            private var draw = 0
            private var transform = 0

            fun update(world: World, pose: FloatBuffer) {
                val man = world.soldier
                val weapon = sling.weapon(man)
                if (weapon != held) {
                    val manager = engine.renderableManager
                    if (weapon != null) {
                        val mesh = weapons.getValue(weapon)
                        if (draw == 0) {
                            val cloth = slingCloth
                            val id = entity()
                            RenderableManager.Builder(1)
                                .boundingBox(Box(0f, 0f, 0f, 1f, 1f, 1f)).culling(false)
                                .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, mesh.vertices, mesh.indices)
                                .material(0, cloth).castShadows(false).receiveShadows(false).build(engine, id)
                            val transforms = engine.transformManager
                            transform = if (transforms.hasComponent(id)) transforms.getInstance(id) else transforms.create(id)
                            draw = manager.getInstance(id)
                            scene.addEntity(id)
                            releases.addFirst { scene.removeEntity(id) }
                        } else manager.setGeometryAt(draw, 0, RenderableManager.PrimitiveType.TRIANGLES,
                            mesh.vertices, mesh.indices)
                    }
                    manager.setLayerMask(draw, 255, if (weapon == null) 0 else 1)
                    held = weapon
                }
                if (weapon != null) engine.transformManager.setTransform(transform, sling.matrix(pose, man, weapon))
            }
        }

        private fun cloth(joints: Texture): MaterialInstance {
            val cloth = own(material.createInstance(), engine::destroyMaterialInstance)
            cloth.setParameter("joints", joints, nearest)
            cloth.setParameter("magazineDelta", MaterialInstance.FloatElement.MAT4, seated, 0, 1)
            cloth.setParameter("mechanism", 0f, 0f, 0f, 0f)
            cloth.setParameter("dressing", 0f, 0f, 0f, 0f)
            flare.attach { x, z, inverseRadius, strength ->
                cloth.setParameter("flare", x, z, inverseRadius, strength)
            }
            return cloth
        }

        private fun add(uniform: Uniform, weapon: Weapon): Int {
            val gun = weapons.getValue(weapon)
            val joints = own(Texture.Builder().width(4).height(JOINTS + 1).levels(1)
                .sampler(Texture.Sampler.SAMPLER_2D).format(Texture.InternalFormat.RGBA32F)
                .build(engine), engine::destroyTexture)
            palettes.add(joints)
            val cloth = cloth(joints)
            if (draws.isEmpty()) playerCloth = cloth
            val id = entity()
            RenderableManager.Builder(2)
                .boundingBox(Box(80f, 4f, 110f, 84f, 12f, 114f)).culling(false)
                .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, uniform.vertices, uniform.indices, 0, uniform.bareCount)
                .geometry(1, RenderableManager.PrimitiveType.TRIANGLES, gun.vertices, gun.indices)
                .material(0, cloth).material(1, cloth).castShadows(false).receiveShadows(false).build(engine, id)
            scene.addEntity(id)
            releases.addFirst { scene.removeEntity(id) }
            return engine.renderableManager.getInstance(id)
        }

        // Filament holds the JNI buffer until its upload callback. A later frame can
        // replace the pose before the render thread has consumed the preceding one.
        private fun upload(slot: Int, matrices: FloatBuffer) {
            val buffer = reusable.removeFirstOrNull() ?: ByteBuffer.allocateDirect(64 * (JOINTS + 1))
                .order(ByteOrder.nativeOrder()).asFloatBuffer()
            buffer.clear()
            buffer.put(matrices)
            buffer.flip()
            palettes[slot].setImage(engine, 0, Texture.PixelBufferDescriptor(buffer, Texture.Format.RGBA,
                Texture.Type.FLOAT, 1, 0, 0, 0, handler, Runnable { reusable.addLast(buffer) }))
        }

        fun update(world: World) {
            if (world === current && start.presentationTick == lastTick) return
            val manager = engine.renderableManager
            var next = 0
            fun submit(id: Long, weapon: Weapon?, fallen: app.sherdil.game.night.PatrolPose? = null) {
                // A missing gun collapses in the pose. Its slot is kept for the next pickup.
                val held = weapon?.takeIf { it in weapons } ?: Weapon.INSAS
                if (next == draws.size) {
                    draws.add(add(if (next == 0) ours else theirs, held))
                    equipped.add(held)
                }
                val draw = draws[next]
                if (equipped[next] != held) {
                    val gun = weapons.getValue(held)
                    manager.setGeometryAt(draw, 1, RenderableManager.PrimitiveType.TRIANGLES, gun.vertices, gun.indices)
                    equipped[next] = held
                }
                if (next >= active) manager.setLayerMask(draw, 255, 1)
                val rig = fallen ?: start.pose(id)
                val pose = rig.matrices(world)
                if (next == 0) {
                    val delta = rig.magazineDelta
                    if (delta != null || movingMagazine) {
                        playerCloth.setParameter("magazineDelta", MaterialInstance.FloatElement.MAT4,
                            delta ?: seated, 0, 1)
                        movingMagazine = delta != null
                    }
                    val action = rig.mechanism
                    if (action != null || movingAction) {
                        val m = action ?: seated
                        playerCloth.setParameter("mechanism", m[0], m[1], m[2], m[3])
                        movingAction = action != null
                    }
                    if (dressingOpacity != rig.dressingOpacity || dressingLength != rig.dressingLength) {
                        dressingOpacity = rig.dressingOpacity
                        dressingLength = rig.dressingLength
                        playerCloth.setParameter("dressing", dressingOpacity, dressingLength, 0f, 0f)
                    }
                    left.update(world, pose)
                    right.update(world, pose)
                }
                upload(next, pose)
                next++
            }
            if (route == null) cast()
            submit(world.soldier.id, world.soldier.gun?.weapon)
            val pack = world.soldier.pack
            if (worn != pack) {
                manager.setGeometryAt(draws[0], 0, RenderableManager.PrimitiveType.TRIANGLES,
                    ours.vertices, ours.indices, 0, kitCounts[pack])
                worn = pack
            }
            for (id in world.visible) {
                val foe = world.foe(id) ?: continue
                if (foe.hp > 0) submit(id, foe.kind.weapon)
            }
            for (i in start.falls.bodies.indices) {
                val down = start.falls.bodies[i]
                submit(down.foe.id, down.foe.kind.weapon, down.rig)
            }
            for (i in next until active) manager.setLayerMask(draws[i], 255, 0)
            active = next
            current = world
            lastTick = start.presentationTick
        }
    }

    fun draw(session: NightSession, chase: ChaseCamera, frameTime: Long): Boolean {
        val chain = output ?: return false
        if (!renderer.beginFrame(chain, frameTime)) return false
        val world = session.world
        flare.update(session)
        // Events are already reduced at simulation frequency. Do not move a
        // footstep with the player or restart its fade on a second draw.
        if (lastSounds !== world || lastSoundTick != world.tick) {
            val sound = session.noise
            val centre = sound.centre
            if (centre != null) {
                landscape.setParameter("soundRing", centre.x.toFloat(), centre.y.toFloat(),
                    sound.radius.toFloat(), sound.opacity)
            } else if (ringShown) {
                landscape.setParameter("soundRing", 0f, 0f, 0f, 0f)
            }
            ringShown = centre != null
            lastSoundTick = world.tick
            lastSounds = world
        }
        chase.follow(world, session.view, session.lastHitTick)
        if (projection != chase.fov) {
            projection = chase.fov
            camera.setProjection(projection, aspect, 0.15, 1450.0, Camera.Fov.VERTICAL)
        }
        camera.lookAt(chase.eyeX, chase.eyeY, chase.eyeZ, chase.eyeX + chase.forwardX,
            chase.eyeY + chase.forwardY, chase.eyeZ + chase.forwardZ, 0.0, 1.0, 0.0)
        val feet = world.soldier.pos
        if (world.soldier.raised == 0.0) landscape.setParameter("boots", feet.x.toFloat(), feet.y.toFloat())
        else landscape.setParameter("boots", -500f, -500f)
        if (world.soldier.raised == 3.0) landscape.setParameter("deckBoots", feet.x.toFloat(), feet.y.toFloat())
        else landscape.setParameter("deckBoots", -500f, -500f)
        val leaf = session.armouryLeaf
        if (doorTransform != 0 && doorAngle != leaf.radians) {
            leaf.writeMatrix(doorMatrix)
            engine.transformManager.setTransform(doorTransform, doorMatrix)
            doorAngle = leaf.radians
        }
        for (piece in pieces) {
            val shown = when {
                piece.id == ARMOURY_DOOR -> leaf.shown(chase, world)
                piece.id >= 10_000L -> world.items.any { it.id == piece.id - 10_000L }
                else -> chase.showPiece(piece.id, world)
            }
            if (shown == piece.shown) continue
            engine.renderableManager.setLayerMask(piece.instance, 255, if (shown) 1 else 0)
            piece.shown = shown
        }
        patrol!!.update(world)
        shots?.update(session, chase)
        renderer.render(view)
        renderer.endFrame()
        return true
    }

    fun connect(surface: Surface) {
        check(output == null)
        output = engine.createSwapChain(surface)
    }

    fun resize(width: Int, height: Int, chase: ChaseCamera? = null) {
        view.viewport = Viewport(0, 0, width, height)
        val lens = framing(width, height)
        chase?.resize(width, height)
        aspect = lens.aspect
        projection = chase?.fov ?: lens.degrees
        camera.setProjection(projection, aspect, 0.15, 1450.0, Camera.Fov.VERTICAL)
    }

    fun draw(run: ChapterRun, world: World, frameTime: Long): Boolean {
        val chain = output ?: return false
        val lens = run.lens
        if (projection != lens.fov) {
            projection = lens.fov
            camera.setProjection(projection, aspect, .15, 1450.0, Camera.Fov.VERTICAL)
        }
        camera.lookAt(lens.eyeX, lens.eyeHeight, lens.eyeZ, lens.eyeX, .0, lens.focusZ, .0, 1.0, .0)
        val hero = world.soldier.pos
        landscape.setParameter("boots", hero.x.toFloat(), hero.y.toFloat())
        landscape.setParameter("flare", run.ticks / 30f, 0f, 0f, 0f)
        checkNotNull(route).update(run)
        val bodies = checkNotNull(patrol)
        bodies.update(world)
        if (!renderer.beginFrame(chain, frameTime)) return false
        try {
            shots?.update(bodies.bursts, lens)
            renderer.render(view)
        } finally {
            renderer.endFrame()
        }
        return true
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
