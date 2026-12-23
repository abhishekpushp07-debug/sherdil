package app.sherdil.game.night

import app.sherdil.rules.Foe
import app.sherdil.rules.World

/**
 * Built by ChowkiAssets with the offline map. Only plain Kotlin state and joint buffers
 * cross the handoff. The worker never ticks the game or touches a Filament object.
 */
internal class PatrolStart(val session: NightSession = NightSession()) {
    private val fallen = GuardFalls()
    val falls: GuardFalls
        get() {
            syncWorld()
            return fallen
        }
    private val bodies = mutableMapOf<Long, PatrolPose>()
    private val roster = ArrayList<Foe>()
    private var current: World? = null
    private var observed = -1L

    init {
        val world = session.world
        observe(world)
        for (body in bodies.values) body.matrices(world)
        session.afterTick = ::observe
        session.bursts.contact = fallen::point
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
