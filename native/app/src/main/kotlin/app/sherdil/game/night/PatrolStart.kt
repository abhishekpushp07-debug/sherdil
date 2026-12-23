package app.sherdil.game.night

import app.sherdil.rules.World

/**
 * Built by ChowkiAssets with the offline map. Only plain Kotlin state and joint buffers
 * cross the handoff. The worker never ticks the game or touches a Filament object.
 */
internal class PatrolStart(val session: NightSession = NightSession()) {
    private val bodies = mutableMapOf<Long, PatrolPose>()
    private var current: World? = null
    private var observed = -1L

    init {
        val world = session.world
        observe(world)
        for (body in bodies.values) body.matrices(world)
        session.afterTick = ::observe
        session.muzzle = { id ->
            val now = session.world
            if (id == now.soldier.id || id in now.visible && now.foe(id)?.let { it.hp > 0 } == true)
                pose(id).muzzle(now) else null
        }
    }

    private fun observe(world: World) {
        if (world !== current || world.tick < observed) {
            bodies.clear()
            current = world
        }
        val hero = world.soldier.id
        bodies.getOrPut(hero) { PatrolPose(hero, true) }.observe(world)
        for (id in world.visible) {
            val foe = world.foe(id) ?: continue
            if (foe.hp > 0) bodies.getOrPut(id) { PatrolPose(id, false) }.observe(world)
        }
        observed = world.tick
    }

    fun pose(id: Long): PatrolPose {
        // A retry can present a new world before its first tick callback.
        val world = session.world
        if (current !== world || observed != world.tick) observe(world)
        return bodies.getValue(id)
    }
}
