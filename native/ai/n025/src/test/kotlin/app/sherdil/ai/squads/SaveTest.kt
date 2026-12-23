package app.sherdil.ai.squads

import app.sherdil.ai.fight.Spot
import app.sherdil.ai.senses.Heard
import app.sherdil.rules.FoeKind
import app.sherdil.rules.SquadRole
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import app.sherdil.save.Place
import app.sherdil.save.Records
import app.sherdil.save.SAMPLE
import app.sherdil.save.assertPartIsSaved
import app.sherdil.save.sampleWorld
import app.sherdil.save.saveAndOpen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertSame

/** This world with its squads as a save gives them back. The save module's own world carries them there. */
fun saved(world: World): World {
    val carrier = sampleWorld().also { it.parts[Squads.NAME] = world.parts.getValue(Squads.NAME) }
    val opened = Records(rules = 1, { Place(SAMPLE) }, listOf(SquadsCodec)).saveAndOpen(carrier)
    return world.copy().also { it.parts[Squads.NAME] = Squads.of(opened) }
}

class SaveTest {
    @Test
    fun `Squad · a save keeps everything the squads know`() {
        val plan = SquadPlan(
            listOf(PlannedSquad(3, listOf(11, 12)), PlannedSquad(4, listOf(13))),
            listOf(EntryPoint(1, Vec2(10.0, 20.0), EntryKind.DOOR), EntryPoint(2, Vec2(30.0, 40.0), EntryKind.EDGE)),
            Reinforcements(listOf(listOf(FoeKind.SARDAR, FoeKind.DHAAVA), listOf(FoeKind.GOLABAAZ)), cap = 2, optional = false),
        )
        val squads = Squads.build(field(man(11, 1.0, 1.0), man(12, 2.0, 2.0), man(13, 3.0, 3.0)).world(1), plan)
        for ((index, squad) in squads.all.withIndex()) {
            fun contact(id: Long) = Contact(Vec2(index + 1.5, 7.0), seen = 40 + id, message = 50 + id, blur = 2.0 + id)
            squad.state = Mood.SEARCHING
            squad.combatTicks = 70 + index
            squad.lastKnown = contact(5)
            squad.call = Call(caller = 11, Vec2(8.0, 9.0), contact(6), due = 900)
            squad.called = true
            for (member in squad.members) {
                member.job = SquadRole.COMMAND
                member.half = Half.RIGHT
                member.order = Order.MOVE
                member.contact = contact(member.id)
                member.voice = Voice.TOLD
                member.words = Heard(Vec2(2.0, 3.0), tick = 41, radius = 25.0, blur = 1.0)
                member.sent = Spot(cover = 5, Vec2(4.0, 5.0), Vec2(5.0, 5.0))
                member.waited = 12
            }
            squads.messages += Message(sender = 11 + index.toLong(), contact(7), sent = 80, due = 140)
            squads.waiting += Waiting(
                id = 20 + index.toLong(), Vec2(5.0, 6.0), listOf(Vec2(1.0, 2.0), Vec2(3.0, 4.0)), listOf(FoeKind.SARDAR, FoeKind.DHAAVA), since = 77, optional = false, contact(8),
            )
        }
        squads.coming += squads.waiting.map { it.copy(id = it.id + 10) }
        squads.answered += listOf(58L, 59L)
        squads.nextMessage = 60
        squads.aired = 45
        assertPartIsSaved(SquadsCodec, squads, rebuilt = setOf("Squads.byFoe"))
    }

    @Test
    fun `Squad · a squad from a save is one squad, whoever asks for it`() {
        val world = walled("saved", man(1, 50.0, 60.0), man(2, 74.0, 60.0)).with(SquadPlan(listOf(PlannedSquad(1, listOf(1, 2))))).world(1)
        val squads = Squads.of(saved(world))
        for (foe in world.foes) assertSame(squads.all.single(), squads[foe])
    }

    @Test
    fun `Squad · a fight goes on as before after a save in the middle of a call`() {
        val world = walled("saved", man(1, 50.0, 60.0, FoeKind.RADIOWALA), man(2, 74.0, 60.0), man(3, 150.0, 60.0, FoeKind.RADIOWALA))
            .with(SquadPlan(
                listOf(PlannedSquad(1, listOf(1, 2)), PlannedSquad(2, listOf(3))),
                listOf(EntryPoint(1, Vec2(150.0, 100.0), EntryKind.DOOR)), Reinforcements(listOf(listOf(FoeKind.DHAAVA))),
            )).world(1)
        // While the report is on the air, in the middle of the call, and while help is on its way.
        until<Radio>(world)
        val rules = real.withArrivals()
        fun checkSave() {
            val again = saved(world)
            assertEquals(world.fingerprint(), again.fingerprint())
            val log = play(world.copy(), 2_200, rules)
            assertEquals(log, play(again, 2_200, rules))
            assertEquals(1, log.only<Arrived>().size)
        }
        play(world, 20)
        assertEquals(1, Squads.of(world).messages.size)
        checkSave()
        until<HelpCall>(world)
        play(world, 20)
        assertNotNull(Squads.of(world).all.first().call)
        checkSave()
        play(world, 600)
        assertEquals(1, Squads.of(world).coming.size)
        checkSave()
    }
}
