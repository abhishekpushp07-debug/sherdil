package app.sherdil.ai.squads

import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StaleCallTest {
    @Test
    fun `Squad · a sound long after the fight brings no call`() {
        // Man 2 fights alone, and the radio man is too far off to know. Man 3 is told and stays far, so he never forgets.
        val plan = SquadPlan(
            listOf(PlannedSquad(1, listOf(1, 2, 3))), listOf(EntryPoint(1, Vec2(150.0, 100.0), EntryKind.DOOR)), Reinforcements(listOf(listOf(FoeKind.DHAAVA))),
        )
        val world = walled("stale", man(1, 95.0, 60.0, FoeKind.RADIOWALA), man(2, 50.0, 60.0), man(3, 70.0, 60.0)).with(plan).world(1)
        val shot = 3_400L
        val rules = real.with(Stage.NOISE) { Senses.of(it)[3L].far = true }
            .with(Stage.FIRE) { if (it.tick == shot) it.events += Event.Noise(it.soldier.id, Vec2(110.0, 90.0), radius = 60.0) }
        play(world, 320, rules)
        val squad = Squads.of(world).all.first()
        assertTrue(squad.combatTicks >= SquadTable.CALL_TICKS, "They fought long enough for a call")
        world.soldier.pos = Vec2(190.0, 20.0)
        play(world, (shot - world.tick).toInt(), rules)
        assertEquals(Mood.CALM, squad.state)
        val late = play(world, 400, rules)
        assertTrue(Senses.of(world)[1L].heard != null, "The radio man hears the shot")
        assertEquals(emptyList(), late.only<HelpCall>())
    }

    @Test
    fun `Squad · nobody calls once the squad has calmed down, although one man is still wary`() {
        val help = Reinforcements(listOf(listOf(FoeKind.DHAAVA)))
        val trial = Trial(field(man(1, 100.0, 100.0), man(2, 200.0, 100.0, FoeKind.RADIOWALA))
            .with(SquadPlan(listOf(PlannedSquad(1, listOf(1, 2))), listOf(EntryPoint(1, Vec2(10.0, 10.0), EntryKind.DOOR)), help)).world(1))
        trial.notices(1, 150.0, 90.0)
        repeat(250) { trial.think(1, Alarm.COMBAT, Vec2(150.0, 90.0)); trial.step() }
        val squad = trial.squads.all.single()
        trial.member(2).contact = trial.member(1).contact
        repeat(5) { for (id in 1L..2L) trial.think(id, Alarm.SUSPICIOUS, Vec2(150.0, 90.0)); trial.step() }
        assertEquals(Mood.CALM, squad.state)
        assertEquals(emptyList(), trial.all<HelpCall>())
    }
}
