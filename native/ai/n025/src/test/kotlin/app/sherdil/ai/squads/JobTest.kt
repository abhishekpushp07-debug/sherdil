package app.sherdil.ai.squads

import app.sherdil.rules.FoeKind
import app.sherdil.rules.SquadRole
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

    private fun jobs(trial: Trial): List<SquadRole?> {
        trial.step(2)
        return trial.squads.all.single().members.map { it.job }
    }

    @Test
    fun `Squad · jobs follow the archetypes`() {
        // Every kind keeps the job of its row while the squad has a line, at load and in the fight.
        val whole = fight(*FoeKind.entries.toTypedArray())
        assertEquals(FoeKind.entries.map { it.squad }, whole.squads.all.single().members.map { it.job })
        assertEquals(FoeKind.entries.map { it.squad }, jobs(whole))

        // Dhaavas alone keep one line man: the healthiest, or the lowest id among equals.
        assertEquals(listOf(SquadRole.LINE, SquadRole.FLANK, SquadRole.FLANK), jobs(fight(FoeKind.DHAAVA, FoeKind.DHAAVA, FoeKind.DHAAVA)))
        val hurt = fight(FoeKind.DHAAVA, FoeKind.DHAAVA, FoeKind.DHAAVA)
        hurt.world.foe(1)!!.hp = 50.0
        hurt.world.foe(2)!!.hp = 60.0
        assertEquals(listOf(SquadRole.FLANK, SquadRole.FLANK, SquadRole.LINE), jobs(hurt))
        // He keeps the line when he is hurt in turn, and the next one takes it when he falls.
        hurt.world.foe(3)!!.hp = 1.0
        assertEquals(listOf(SquadRole.FLANK, SquadRole.FLANK, SquadRole.LINE), jobs(hurt))
        hurt.shots += hurt.world.tick to 3L
        assertEquals(listOf(SquadRole.FLANK, SquadRole.LINE, null), jobs(hurt))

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
            assertEquals(listOf(SquadRole.COMMAND, SquadRole.LINE, SquadRole.FLANK, SquadRole.FLANK, SquadRole.FLANK), jobs(squad))
            lose(squad, 5)
            lose(squad, 2)
            assertEquals(listOf(SquadRole.COMMAND, null, SquadRole.LINE, SquadRole.FLANK, null), jobs(squad))
        }
        // A man who comes near again takes up his own job.
        val back = fight(FoeKind.SARDAR, FoeKind.BANDOOKCHI)
        back.sense(2).far = true
        assertEquals(listOf(SquadRole.COMMAND, null), jobs(back))
        back.sense(2).far = false
        assertEquals(listOf(SquadRole.COMMAND, SquadRole.LINE), jobs(back))

        // Only a flanker can take the line, and only once there is a fight.
        val others = arrayOf(FoeKind.RADIOWALA, FoeKind.GOLABAAZ, FoeKind.PEHREDAR, FoeKind.DHAALWALA)
        assertEquals(others.map { it.squad }, jobs(fight(*others)))
        val calm = fight(FoeKind.DHAAVA, FoeKind.DHAAVA)
        calm.think(1, Alarm.ALERT)
        assertEquals(listOf<SquadRole?>(SquadRole.FLANK, SquadRole.FLANK), jobs(calm))
    }

    @Test
    fun `Squad · each squad keeps its own line and flankers go back after the fight`() {
        val trial = Trial(
            field(
                man(1, 50.0, 50.0, FoeKind.DHAAVA), man(2, 60.0, 50.0, FoeKind.DHAAVA),
                man(3, 200.0, 50.0, FoeKind.DHAAVA), man(4, 210.0, 50.0, FoeKind.DHAAVA),
            ),
            listOf(1, 2), listOf(3, 4),
        )
        trial.world.foe(3)!!.hp = 60.0
        trial.world.foe(4)!!.hp = 50.0
        fun jobs() = (1L..4L).map { trial.member(it).job }
        for (id in listOf(1L, 3L)) trial.think(id, Alarm.COMBAT)
        trial.step(2)
        assertEquals(listOf<SquadRole?>(SquadRole.LINE, SquadRole.FLANK, SquadRole.LINE, SquadRole.FLANK), jobs())
        for (id in listOf(1L, 3L)) trial.think(id, Alarm.ROUTINE)
        trial.step(2)
        assertEquals(List<SquadRole?>(4) { SquadRole.FLANK }, jobs())
    }
}
