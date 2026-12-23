package app.sherdil.game.night

import app.sherdil.rules.Foe
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.World

/**
 * Built by ChowkiAssets with the offline map. Only plain Kotlin state and joint buffers
 * cross the handoff. The worker never ticks the game or touches a Filament object.
 */
internal class PatrolStart(val session: NightSession = NightSession()) {
    private val fallen = GuardFalls()
    val confirmations = HitConfirmations()
    val falls: GuardFalls
        get() {
            syncWorld()
            return fallen
        }
    private val bodies = mutableMapOf<Long, PatrolPose>()
    private val roster = ArrayList<Foe>()
    private var current: World? = null
    private var observed = -1L
    private var endFrame: Long? = null
    private var fraction = 0L
    private var shown = 0
    val presentationTick: Long get() = session.world.tick + shown
    val settling: Boolean get() = session.world.status != Status.PLAYING &&
        (confirmations.hasPending(session.world, presentationTick) ||
            fallen.bodies.any { it.age < maxOf(28, it.impact.duration(it.style)) ||
                (session.bursts.bloodEnabled && it.drying) })

    fun pauseLanding() { endFrame = null }

    // A terminal hit stops simulation. Finish just the visible movement and
    // short effects, leaving the recorded result, health and world clock alone.
    fun present(nanos: Long) {
        syncWorld()
        if (!settling) return
        val previous = endFrame
        if (previous != null && nanos <= previous) return
        endFrame = nanos
        if (previous == null) return
        fraction += (nanos - previous).coerceAtMost(2_000_000_000L) * TICKS_PER_SECOND
        while (fraction >= 1_000_000_000L && settling) {
            fraction -= 1_000_000_000L
            shown++
            for (i in fallen.bodies.indices) fallen.bodies[i].advance(presentationTick)
            session.bursts.finishFrame()
        }
    }

    init {
        val world = session.world
        observe(world)
        for (body in bodies.values) body.matrices(world)
        session.afterTick = ::observe
        session.bursts.contact = fallen::point
        session.bursts.boot = { step -> pose(step.who).bootContact(session.world, step) }
        // SpentCases checks visibility and the equipped weapon before requesting a pose.
        session.bursts.receiver = { id -> pose(id).receiver(session.world) }
        session.muzzle = { id ->
            val now = session.world
            if (id == now.soldier.id || id in now.visible && now.foe(id)?.let { it.hp > 0 } == true)
                pose(id).muzzle(now) else null
        }
    }

    private fun observe(world: World) {
        if (world !== current || world.tick < observed) {
            bodies.clear()
            fallen.clear()
            shown = 0
            fraction = 0L
            endFrame = null
            roster.clear()
            current = world
        }
        // Keep a temporarily concealed guard's gait, but retire a removed
        // body's rig and weapon even if a replacement reuses its numeric id.
        // The identity scan only runs when the roster actually changes.
        if (roster != world.foes) {
            for (old in roster) if (old !in world.foes) bodies.remove(old.id)
            roster.clear()
            roster.addAll(world.foes)
        }
        val hero = world.soldier.id
        bodies.getOrPut(hero) { PatrolPose(hero, true) }.observe(world)
        for (id in world.visible) {
            val foe = world.foe(id) ?: continue
            if (foe.hp > 0) bodies.getOrPut(id) { PatrolPose(id, false) }.observe(world)
        }
        fallen.observe(world, bodies)
        confirmations.observe(world, fallen::point)
        for (i in roster.indices) if (roster[i].hp <= 0.0) bodies.remove(roster[i].id)
        observed = world.tick
    }

    // Terrain reads landing marks before the shadow pass asks for a pose.
    // Either access must see the replacement world even before its first tick.
    private fun syncWorld() {
        val world = session.world
        if (current !== world || observed != world.tick) observe(world)
    }

    fun pose(id: Long): PatrolPose {
        syncWorld()
        return bodies.getValue(id)
    }
}
