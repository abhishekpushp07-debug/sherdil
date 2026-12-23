package app.sherdil.ai.squads

import app.sherdil.ai.minds.Pose
import app.sherdil.ai.minds.mindOf
import app.sherdil.rules.FoeKind
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Vec2
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Who calls, and when. The men are in combat whenever the test says so, and nobody can hit the soldier. */
class CallerTest {
    private val help = Reinforcements(List(2) { listOf(FoeKind.DHAAVA) }, cap = 2)
    private val doors = listOf(EntryPoint(1, Vec2(10.0, 10.0), EntryKind.DOOR), EntryPoint(2, Vec2(280.0, 10.0), EntryKind.DOOR))

    private fun callers(vararg men: ScenarioFoe, squads: List<List<Long>> = listOf(men.map { it.id })) = Trial(
        field(*men).with(SquadPlan(
            squads.mapIndexed { index, ids -> PlannedSquad(index + 1L, ids) },
            listOf(EntryPoint(1, Vec2(10.0, 10.0), EntryKind.DOOR)), Reinforcements(List(2) { listOf(FoeKind.DHAAVA) }, cap = 2),
        )).world(1),
    )

    private fun pair(first: FoeKind = FoeKind.BANDOOKCHI, second: FoeKind = FoeKind.BANDOOKCHI) =
        callers(man(1, 100.0, 100.0, first), man(2, 105.0, 100.0, second))

    /** These men stay in combat for so many ticks. */
    private fun Trial.fight(ticks: Int, vararg men: Long) = repeat(ticks) {
        for (id in men) think(id, Alarm.COMBAT, Vec2(150.0, 90.0))
        step()
    }

    private fun Trial.calls() = all<HelpCall>().map { (tick, call) -> Triple(tick, call.caller, call.stage) }

    @Test
    fun `Squad · a search alone brings no call, but one that is due goes out in it`() {
        fun searching(fought: Int, ticks: Int) = callers(man(1, 100.0, 100.0), man(2, 200.0, 100.0, FoeKind.RADIOWALA)).also { trial ->
            trial.notices(1, 150.0, 90.0)
            trial.fight(fought, 1)
            // The radio man learns of it only now, when nobody sees the soldier any more.
            trial.member(2).contact = trial.member(1).contact
            repeat(ticks) {
                for (id in 1L..2L) trial.think(id, Alarm.ALERT, Vec2(150.0, 90.0))
                trial.step()
            }
        }
        // They fought for 239 ticks, one too few, and then searched for far longer than that. One more tick of fighting is enough.
        val short = searching(fought = 240, ticks = 300)
        assertEquals(239, short.squads.all.single().combatTicks)
        assertEquals(emptyList(), short.calls())
        short.fight(2, 1)
        assertEquals(listOf(2L to CallStage.START), short.calls().map { it.second to it.third })
        // They fought long enough, so he calls in the first tick of the search.
        assertEquals(listOf(Triple(250L, 2L, CallStage.START)), searching(fought = 250, ticks = 5).calls())
    }

    @Test
    fun `Squad · the next radio man calls after the first was stopped, before or during his call`() {
        for (death in listOf(100, 280)) {
            val trial = pair(FoeKind.RADIOWALA, FoeKind.RADIOWALA)
            trial.notices(1, 150.0, 90.0)
            trial.fight(death, 1, 2)
            trial.world.foe(1)!!.hp = 0.0
            trial.fight(400 - death, 2)
            val second = if (death == 100) 240L else 281L
            val first = if (death == 100) emptyList() else listOf(Triple(240L, 1L, CallStage.START), Triple(280L, 1L, CallStage.CUT))
            assertEquals(first + Triple(second, 2L, CallStage.START) + Triple(second + 90, 2L, CallStage.SENT), trial.calls())
        }
    }

    @Test
    fun `Squad · a radio man calls before a Sardar`() {
        val trial = pair(FoeKind.SARDAR, FoeKind.RADIOWALA)
        trial.notices(1, 150.0, 90.0)
        trial.fight(242, 1, 2)
        assertEquals(listOf(Triple(240L, 2L, CallStage.START)), trial.calls())
    }

    @Test
    fun `Squad · a hit does not end the call, and the call keeps its place and number`() {
        val trial = pair(FoeKind.RADIOWALA)
        trial.notices(1, 150.0, 90.0)
        trial.fight(260, 1)
        trial.shots += 270L to 1L
        trial.notices(2, 170.0, 60.0)
        trial.fight(80, 1)
        val calls = trial.all<HelpCall>().map { it.second }
        assertEquals(listOf(CallStage.START, CallStage.SENT), calls.map { it.stage })
        assertEquals(calls[0].contact, calls[1].contact)
        assertEquals(170.0, trial.squads.all.single().lastKnown?.place?.x)
        val numbers = trial.all<Shout>().map { it.second.contact.message } + trial.all<Radio>().map { it.second.contact.message }.distinct() + calls[0].contact.message
        assertEquals(numbers.distinct(), numbers)
    }

    @Test
    fun `Squad · every squad has its own caller, and each of them kneels`() {
        val trial = callers(man(1, 50.0, 100.0, FoeKind.RADIOWALA), man(2, 200.0, 100.0, FoeKind.RADIOWALA), squads = listOf(listOf(1), listOf(2)))
        trial.notices(1, 60.0, 90.0)
        trial.notices(2, 210.0, 90.0)
        trial.fight(245, 1, 2)
        assertEquals(listOf(Triple(240L, 1L, CallStage.START), Triple(240L, 2L, CallStage.START)), trial.calls())
        assertEquals(listOf(Pose.KNEEL, Pose.KNEEL), trial.world.foes.map { mindOf(trial.world, it).pose })
    }

    @Test
    fun `Squad · help may use every entry of the map`() {
        val trial = Trial(field(man(1, 100.0, 100.0, FoeKind.RADIOWALA)).with(SquadPlan(listOf(PlannedSquad(1, listOf(1))), doors, help)).world(1))
        val call = HelpCall(CallStage.SENT, squad = 1, caller = 1, at = Vec2(100.0, 100.0), Contact(Vec2(150.0, 90.0), seen = 1, message = 9))
        assertEquals(doors.map { it.pos }, answer(trial.world, call)?.entries)
    }

    @Test
    fun `Squad · the Sardar calls when the radio man has given up`() {
        val trial = Trial(
            field(man(1, 105.0, 100.0, FoeKind.RADIOWALA), man(2, 100.0, 100.0, FoeKind.SARDAR))
                .with(SquadPlan(listOf(PlannedSquad(1, listOf(1, 2))), doors, help)).world(1),
        )
        trial.notices(2, 150.0, 90.0)
        repeat(242) {
            if (it == 100) trial.think(1, Alarm.ROUTINE)
            trial.think(2, Alarm.COMBAT, Vec2(150.0, 90.0))
            trial.step()
        }
        assertEquals(Alarm.ROUTINE, trial.alarm(1))
        assertNull(trial.member(1).contact)
        assertEquals(listOf(Triple(240L, 2L, CallStage.START)), trial.all<HelpCall>().map { (tick, call) -> Triple(tick, call.caller, call.stage) })
    }
}
