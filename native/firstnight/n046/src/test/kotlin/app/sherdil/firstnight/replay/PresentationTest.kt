package app.sherdil.firstnight.replay

import app.sherdil.actors.cues.Cues
import app.sherdil.actors.foe.FoeBody
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.walk.Walker
import app.sherdil.firstnight.FirstNight
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import app.sherdil.save.Played
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals

class PresentationTest {
    /** Everything there is today that shows a night, with a seed of its own. */
    private class Stage(private val seed: Long) {
        private val cues = Cues()
        private val soldier = Walker(0, seed)
        private val foes = mutableMapOf<Long, FoeBody>()

        /** The whole picture as text, so that two can be compared. */
        val pictures = mutableListOf<String>()

        fun show(world: World) {
            cues.observe(world)
            soldier.observe(world)
            for (foe in world.foes) foes.getOrPut(foe.id) { FoeBody(foe.id, seed) }.observe(world, cues[foe.id])
            // A picture is made without the world, so one a second is enough.
            if (world.tick % 30 == 0L) pictures += foes.values.joinToString { body -> body.sample(0.5)!!.pose.let { pose -> "${Bone.entries.map { bone -> pose[bone] }}" } }
        }
    }

    private fun night(show: (World) -> Unit): Pair<List<String>, World> {
        val ticks = mutableListOf<String>()
        val played = FirstNight.mission.play(logs, won.log) {
            show(it)
            ticks += it.fingerprint()
        }
        return ticks to assertIs<Played.Done>(played).world
    }

    @Test
    fun `Show · another seed for the bodies, or no bodies at all, changes nothing in the night`() {
        val stages = listOf(Stage(1), Stage(2))
        val (without, world) = night {}
        for (stage in stages) assertEquals(without, night(stage::show).first)
        assertNotEquals(stages[0].pictures, stages[1].pictures, "The seed of the bodies does nothing, so this proves nothing")
        // The fingerprint holds the random numbers, health, things and the memory of the enemies. The night was a real one.
        assertEquals(won.world.fingerprint(), world.fingerprint())
    }
}
