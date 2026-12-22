package app.sherdil.ai.squads

import app.sherdil.rules.FoeKind
import com.google.gson.JsonParser
import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals

class JobTest {
    /** The squad fights from the first tick. The men stand in a row, 10 m apart, with ids from 1 in the order given. */
    private fun fight(vararg kinds: FoeKind): Trial {
        val men = kinds.mapIndexed { index, kind -> man(index + 1L, 100.0 + index * 10, 100.0, kind) }
        return Trial(field(*men.reversed().toTypedArray()), men.map { it.id }.reversed()).also {
            it.think(1, Alarm.COMBAT)
        }
    }

    private fun jobs(trial: Trial): List<Job?> {
        trial.step(2)
        return trial.squads.all.single().members.map { it.job }
    }

    @Test
    fun `Squad · jobs follow the archetypes`() {
        val table = JsonParser.parseString(Path.of(System.getProperty("repo"), "design2/enemies.json").readText()).asJsonArray
        assertEquals(
            table.associate { it.asJsonObject.get("id").asString to it.asJsonObject.get("squad").asString },
            FoeKind.entries.associate { it.id to it.job.name.lowercase() },
        )

        // Every kind keeps the job of its row while the squad has a line, at load and in the fight.
        val whole = fight(*FoeKind.entries.toTypedArray())
        assertEquals(FoeKind.entries.map { it.job }, whole.squads.all.single().members.map { it.job })
        assertEquals(FoeKind.entries.map { it.job }, jobs(whole))

        // Dhaavas alone keep one line man: the healthiest, or the lowest id among equals.
        assertEquals(listOf(Job.LINE, Job.FLANK, Job.FLANK), jobs(fight(FoeKind.DHAAVA, FoeKind.DHAAVA, FoeKind.DHAAVA)))
        val hurt = fight(FoeKind.DHAAVA, FoeKind.DHAAVA, FoeKind.DHAAVA)
        hurt.world.foe(1)!!.hp = 50.0
        hurt.world.foe(2)!!.hp = 60.0
        assertEquals(listOf(Job.FLANK, Job.FLANK, Job.LINE), jobs(hurt))
        // He keeps the line when he is hurt in turn, and the next one takes it when he falls.
        hurt.world.foe(3)!!.hp = 1.0
        assertEquals(listOf(Job.FLANK, Job.FLANK, Job.LINE), jobs(hurt))
        hurt.shots += hurt.world.tick to 3L
        assertEquals(listOf(Job.FLANK, Job.LINE, null), jobs(hurt))

        // The only line man is lost. A dead, surrendered or far man gives his job back, and is not chosen himself.
        val losses = listOf<(Trial, Long) -> Unit>(
            { trial, id -> trial.world.foe(id)!!.hp = 0.0 },
            { trial, id -> trial.world.foe(id)!!.surrendered = true },
            { trial, id -> trial.sense(id).far = true },
        )
        for (lose in losses) {
            val squad = fight(FoeKind.SARDAR, FoeKind.BANDOOKCHI, FoeKind.DHAAVA, FoeKind.DHAAVA, FoeKind.DHAAVA)
            squad.world.foe(3)!!.hp = 80.0
            squad.world.foe(4)!!.hp = 70.0
            assertEquals(listOf(Job.COMMAND, Job.LINE, Job.FLANK, Job.FLANK, Job.FLANK), jobs(squad))
            lose(squad, 5)
            lose(squad, 2)
            assertEquals(listOf(Job.COMMAND, null, Job.LINE, Job.FLANK, null), jobs(squad))
        }
        // A man who comes near again takes up his own job.
        val back = fight(FoeKind.SARDAR, FoeKind.BANDOOKCHI)
        back.sense(2).far = true
        assertEquals(listOf(Job.COMMAND, null), jobs(back))
        back.sense(2).far = false
        assertEquals(listOf(Job.COMMAND, Job.LINE), jobs(back))

        // Only a flanker can take the line, and only once there is a fight.
        val others = arrayOf(FoeKind.RADIOWALA, FoeKind.GOLABAAZ, FoeKind.PEHREDAR, FoeKind.DHAALWALA)
        assertEquals(others.map { it.job }, jobs(fight(*others)))
        val calm = fight(FoeKind.DHAAVA, FoeKind.DHAAVA)
        calm.think(1, Alarm.ALERT)
        assertEquals(listOf<Job?>(Job.FLANK, Job.FLANK), jobs(calm))
    }
}
