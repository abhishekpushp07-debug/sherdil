package app.sherdil.game.night

import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.Sense
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Foe
import app.sherdil.rules.World
import app.sherdil.rules.hostile

/** One reusable indicator of how close anyone is to spotting the soldier. */
internal class AwarenessEye {
    enum class State { HIDDEN, NOTICED, SEEN }

    var fill = 0.0
        private set

    val state get() = when {
        fill == 0.0 -> State.HIDDEN
        fill < 1.0 -> State.NOTICED
        else -> State.SEEN
    }

    private var source: Senses? = null
    private var arrived = -1L
    private var guards = emptyList<Foe>()
    private var memories = emptyList<Sense>()

    /** Called at the simulation boundary. Drawing uses only the resolved state and fill. */
    fun read(world: World, senses: Senses? = world.parts.values.firstOrNull { it is Senses } as? Senses) {
        fill = 0.0
        if (source !== senses || guards != world.foes || world.tick < arrived) {
            source = senses
            guards = world.foes.toList()
            memories = emptyList()
            arrived = world.tick
        }
        if (senses == null || guards.isEmpty()) return
        // Stage.END can add a guard after sensing. The lookup creates missing records, so
        // read arrivals on a copy. The next sensing pass visits everyone, even sleepers.
        val pending = if (world.tick == arrived) senses.copy() else null
        if (pending == null && memories.isEmpty()) memories = guards.map { senses[it] }

        var highest = 0.0
        for (i in guards.indices) {
            val foe = guards[i]
            if (!foe.hostile) continue
            val memory = pending?.get(foe) ?: memories[i]
            highest = maxOf(highest, memory.aware)
            if (highest >= Notice.SEEN.aware) break
        }
        fill = (highest / Notice.SEEN.aware).coerceAtMost(1.0)
    }

    companion object {
        const val top = 81f
        const val height = 41f
        const val width = 49f
        // End the stamina track flush with the weapon switch, six units before the eye.
        const val staminaWidth = 155f
        fun left(w: Float) = w - 25f - width
    }
}
