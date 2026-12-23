package app.sherdil.game.expedition

import app.sherdil.game.campaign.Baaz
import app.sherdil.game.campaign.BridgePiece
import app.sherdil.game.campaign.LedgeGrenade
import app.sherdil.game.campaign.ROPE_NORTH
import app.sherdil.game.campaign.bridgePiece
import app.sherdil.game.campaign.forEachBridgePart
import app.sherdil.game.campaign.thrownTransform
import app.sherdil.game.campaign.ChapterRun
import app.sherdil.game.campaign.EscortClip
import app.sherdil.game.campaign.EscortGait
import app.sherdil.game.campaign.Feature
import app.sherdil.game.campaign.FORD_BEARING
import app.sherdil.game.campaign.Rasad
import app.sherdil.game.campaign.RouteLens
import app.sherdil.game.campaign.SceneSink
import app.sherdil.game.campaign.routeProp
import app.sherdil.game.campaign.airborneRock
import app.sherdil.game.campaign.blocksEscort
import app.sherdil.game.campaign.rockTransform
import app.sherdil.game.campaign.routeDressing
import com.google.android.filament.*
import com.google.android.filament.VertexBuffer.AttributeType
import com.google.android.filament.VertexBuffer.VertexAttribute
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Reuse one mesh per kind. No streaming of complete vertex buffers while walking. */
internal class RouteLayer(
    private val engine: Engine,
    private val scene: Scene,
    private val material: MaterialInstance,
    private val entity: () -> Int,
    private val release: (() -> Unit) -> Unit,
    escorts: Map<Feature, EscortClip>,
) : SceneSink {
    private class Slot(val drawable: Int, val transform: Int, var frame: Int)
    private inner class Pool(data: Batch, private val cuts: IntArray? = null) {
        private val bounds = data.bounds
        private val total = data.indexCount
        val vertices = VertexBuffer.Builder().vertexCount(data.count).bufferCount(1)
            .attribute(VertexAttribute.POSITION, 0, AttributeType.FLOAT3, 0, 20)
            .attribute(VertexAttribute.COLOR, 0, AttributeType.UBYTE4, 12, 20)
            .attribute(VertexAttribute.UV0, 0, AttributeType.USHORT2, 16, 20)
            .normalized(VertexAttribute.UV0).normalized(VertexAttribute.COLOR).build(engine)
            .also { vb -> release { engine.destroyVertexBuffer(vb) } }
        val indices = IndexBuffer.Builder().indexCount(data.indexCount)
            .bufferType(IndexBuffer.Builder.IndexType.USHORT).build(engine)
            .also { ib -> release { engine.destroyIndexBuffer(ib) } }
        val slots = ArrayList<Slot>()
        var count = 0
        var active = 0

        init {
            vertices.setBufferAt(engine, 0, data.vertices.duplicate())
            indices.setBuffer(engine, data.indices.duplicate())
        }

        fun next(frame: Int = 0): Int {
            val manager = engine.renderableManager
            val start = cuts?.get(frame) ?: 0
            val length = (cuts?.get(frame + 1) ?: total) - start
            if (count == slots.size) {
                val id = entity()
                val b = bounds
                RenderableManager.Builder(1).boundingBox(Box(b[0], b[1], b[2], b[3], b[4], b[5]))
                    .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, vertices, indices, start, length)
                    .material(0, material).castShadows(false).receiveShadows(false).build(engine, id)
                val transforms = engine.transformManager
                val transform = if (transforms.hasComponent(id)) transforms.getInstance(id) else transforms.create(id)
                slots.add(Slot(manager.getInstance(id), transform, frame))
                scene.addEntity(id)
                release { scene.removeEntity(id) }
            }
            val slot = slots[count]
            if (slot.frame != frame) {
                manager.setGeometryAt(slot.drawable, 0, RenderableManager.PrimitiveType.TRIANGLES,
                    vertices, indices, start, length)
                slot.frame = frame
            }
            if (count >= active) manager.setLayerMask(slot.drawable, 255, 1)
            count++
            return slot.transform
        }

        fun end() {
            for (i in count until active) engine.renderableManager.setLayerMask(slots[i].drawable, 255, 0)
            active = count
            count = 0
        }
    }

    private val pools = arrayOfNulls<Pool>(Feature.entries.size)
    init {
        // Filament keeps each upload alive until consumption. Retain only the index cuts
        // and the union of pose bounds once the scene has been constructed.
        for ((kind, clip) in escorts) pools[kind.ordinal] = Pool(clip.batch, clip.first)
    }

    private lateinit var gait: EscortGait
    private lateinit var lens: RouteLens
    private var columnIndex = 0
    private val matrix = FloatArray(16).apply { this[15] = 1f }
    private val airborne = FloatArray(16)
    private var movingRocks: Pool? = null
    private var ridge = false
    private val crossing = arrayOfNulls<Pool>(BridgePiece.entries.size)

    override fun elevated(kind: Feature, x: Double, y: Double, scale: Double, lift: Double, roll: Double) {
        if (kind == Feature.THROWN) {
            if (y < rearCull || y - north > 75.0) return
            val pool = pools[kind.ordinal] ?: Pool(checkNotNull(routeProp(kind))).also { pools[kind.ordinal] = it }
            thrownTransform(airborne, x, y, scale, lift, roll)
            engine.transformManager.setTransform(pool.next(), airborne)
            return
        }
        if (kind != Feature.ROCK || lift == .0 && roll == .0) return put(kind, x, y, scale)
        if (y < rearCull || y - north > 75.0) return
        val pool = movingRocks ?: Pool(airborneRock()).also { movingRocks = it }
        rockTransform(airborne, x, y, scale, lift, roll)
        engine.transformManager.setTransform(pool.next(), airborne)
    }

    private var rearCull = -10.0
    private var mountTurn = .0
    private var east = .0
    private var north = .0

    override fun put(kind: Feature, x: Double, y: Double, scale: Double) {
        // Animal identity comes from its formation slot, never the number still in view.
        val index = if (kind == Feature.MULE) columnIndex++ else 0
        val ahead = y - north
        if (y < rearCull || ahead > 75.0 || abs(x - east) > 34.0 + maxOf(0.0, ahead)) return
        if (ridge && kind == Feature.BRIDGE) return
        if (kind == Feature.ROCK && !LedgeGrenade.isCoverRock(x, y) && abs(x - east) < 1.7 * scale && ahead in -3.0..(.35 * scale)) return
        // Cut away an occluding roof or canopy when the soldier goes behind it.
        if (ahead in -7.0..0.0 && abs(x - east) < 2.7 * scale &&
            (kind == Feature.HOUSE || kind == Feature.TREE || kind == Feature.SCHOOL)) return
        if (lens.overview && blocksEscort(kind, x, y, scale, lens, gait)) return
        val pool = pools[kind.ordinal] ?: Pool(routeProp(kind) ?: return).also { pools[kind.ordinal] = it }
        val moving = kind == Feature.MULE || kind.ordinal in Feature.FAMILY.ordinal..Feature.FAMILY_F.ordinal
        val frame = if (moving) gait.frame(kind, index) else 0
        val turn = when {
            moving -> gait.heading(kind, index)
            kind == Feature.GUN || kind == Feature.FIRING_GUN -> mountTurn
            else -> .0
        }
        matrix[0] = if (turn != .0) (scale * cos(turn)).toFloat() else scale.toFloat()
        matrix[2] = if (turn != .0) (scale * sin(turn)).toFloat() else 0f
        matrix[5] = scale.toFloat()
        matrix[8] = -matrix[2]
        matrix[10] = matrix[0]
        matrix[12] = (80.0 + x).toFloat()
        matrix[14] = (430.0 - y).toFloat()
        engine.transformManager.setTransform(pool.next(frame), matrix)
    }

    fun update(run: ChapterRun) {
        val chapter = run.chapter
        gait = run.gait
        lens = run.lens
        columnIndex = 0
        mountTurn = if (chapter is Rasad) chapter.mountYaw - FORD_BEARING else .0
        east = chapter.x
        north = chapter.y
        rearCull = run.lens.rearCull
        ridge = chapter is Baaz
        chapter.scene(this)
        if (chapter is Baaz && ROPE_NORTH >= rearCull && ROPE_NORTH - north <= 75.0) {
            forEachBridgePart(chapter.bridgeTick, airborne) { part ->
                val pool = crossing[part.ordinal] ?: Pool(bridgePiece(part)).also { crossing[part.ordinal] = it }
                engine.transformManager.setTransform(pool.next(), airborne)
            }
        }
        if (ridge) for (pool in crossing) pool?.end()
        routeDressing(run.operation, run.lens.dressingNorth, this, north)
        for (pool in pools) pool?.end()
        movingRocks?.end()
    }
}
