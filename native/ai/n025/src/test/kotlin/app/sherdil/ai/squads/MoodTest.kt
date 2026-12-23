package app.sherdil.ai.squads

import app.sherdil.ai.minds.mindOf
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MoodTest {
    @Test
    fun `Squad · mood follows the members`() {
        // The men stand too far apart to hear each other, so each keeps the mind the test gives him.
        val trial = Trial(field(man(1, 50.0, 50.0), man(2, 100.0, 50.0), man(3, 150.0, 50.0), man(4, 250.0, 50.0)), listOf(1, 2, 3), listOf(4))
        val squad = trial.squads.all.first()
        fun moods(one: Alarm, two: Alarm, three: Alarm = Alarm.ROUTINE): Mood {
            for ((id, alarm) in listOf(1L to one, 2L to two, 3L to three)) trial.think(id, alarm)
            trial.step()
            return squad.state
        }
        assertEquals(Mood.CALM, moods(Alarm.ROUTINE, Alarm.ROUTINE))
        assertEquals(Mood.SEARCHING, moods(Alarm.ROUTINE, Alarm.ALERT))
        assertEquals(Mood.ENGAGED, moods(Alarm.COMBAT, Alarm.ALERT))
        assertEquals(Mood.ENGAGED, moods(Alarm.ALERT, Alarm.LOST))

        // The fight is timed for the squad, not once for each man in it, and a search only pauses the time.
        assertEquals(1, squad.combatTicks)
        repeat(30) { moods(Alarm.COMBAT, Alarm.COMBAT, Alarm.LOST) }
        assertEquals(31, squad.combatTicks)
        moods(Alarm.ALERT, Alarm.ALERT)
        assertEquals(31, squad.combatTicks)

        // One suspicious man leaves the squad calm but it remembers. Only when all are back at their routine is it over.
        val contact = Contact(Vec2(9.0, 9.0), seen = 1, message = 1)
        squad.lastKnown = contact
        assertEquals(Mood.CALM, moods(Alarm.ROUTINE, Alarm.SUSPICIOUS))
        assertEquals(contact, squad.lastKnown)
        assertEquals(31, squad.combatTicks)
        assertEquals(Mood.CALM, moods(Alarm.ROUTINE, Alarm.ROUTINE))
        assertNull(squad.lastKnown)
        assertEquals(0, squad.combatTicks)

        // The only fighter is shot dead: the squad changes in that same tick, whatever his mind still says.
        assertEquals(Mood.ENGAGED, moods(Alarm.COMBAT, Alarm.ALERT))
        trial.world.foe(1)!!.hp = 1.0
        trial.shots += trial.world.tick to 1L
        assertEquals(Mood.SEARCHING, moods(Alarm.COMBAT, Alarm.ALERT))
        // The next fighter surrenders, and then the last man falls.
        assertEquals(Mood.ENGAGED, moods(Alarm.COMBAT, Alarm.COMBAT))
        trial.world.foe(2)!!.surrendered = true
        assertEquals(Mood.CALM, moods(Alarm.COMBAT, Alarm.COMBAT))
        assertEquals(Mood.ENGAGED, moods(Alarm.COMBAT, Alarm.COMBAT, Alarm.COMBAT))
        squad.lastKnown = contact
        trial.world.foe(3)!!.hp = 0.0
        assertEquals(Mood.CALM, moods(Alarm.COMBAT, Alarm.COMBAT, Alarm.COMBAT))
        assertNull(squad.lastKnown)

        // Each squad has its own mood.
        assertEquals(Mood.CALM, trial.squads.all.last().state)
        trial.think(4, Alarm.COMBAT)
        trial.step()
        assertEquals(listOf(Mood.CALM, Mood.ENGAGED), trial.squads.all.map { it.state })
    }

    @Test
    fun `Squad · a moment far from the fight does not end it`() {
        val trial = Trial(field(man(1, 100.0, 100.0), man(2, 105.0, 100.0)), listOf(1, 2))
        val squad = trial.squads.all.single()
        fun far(away: Boolean) = listOf(1L, 2L).forEach { trial.sense(it).far = away }
        trial.notices(1, 150.0, 90.0)
        trial.step(10)
        val contact = Contact(Vec2(150.0, 90.0), seen = 0, message = 1)
        assertEquals(9, squad.combatTicks)

        far(true)
        trial.step()
        assertEquals(contact, squad.lastKnown)
        assertEquals(9, squad.combatTicks)
        far(false)
        trial.step(30)
        assertEquals(Mood.ENGAGED, squad.state)
        assertEquals(listOf<Contact?>(contact, contact), squad.members.map { it.contact })
        // The tick in which the fight resumes does not count, as at its start.
        assertEquals(9 + 29, squad.combatTicks)

        // Men who are far and back at their routine have forgotten it.
        far(true)
        for (id in listOf(1L, 2L)) trial.think(id, Alarm.ROUTINE)
        trial.step()
        assertNull(squad.lastKnown)
        assertEquals(0, squad.combatTicks)
    }

    @Test
    fun `Squad · one squad's fight does not alarm another`() {
        val trial = Trial(field(man(1, 50.0, 50.0), man(2, 250.0, 50.0)), listOf(1), listOf(2))
        trial.think(1, Alarm.COMBAT)
        trial.step()
        assertEquals(listOf(Mood.ENGAGED, Mood.CALM), trial.squads.all.map { it.state })
    }

    @Test
    fun `Squad · every man forgets the old place when the squad calms down`() {
        val trial = Trial(field(man(1, 100.0, 100.0), man(2, 110.0, 100.0)), listOf(1, 2))
        trial.notices(1, 150.0, 90.0)
        trial.step(2)
        for (id in 1L..2L) trial.think(id, Alarm.ROUTINE)
        trial.step()
        for (id in 1L..2L) assertNull(trial.member(id).contact)
    }

    @Test
    fun `Squad · squads bring pressure with them`() {
        val world = field(man(1, 100.0, 100.0)).world(1)
        Rules.EMPTY.withSquads().step(world, Input())
        assertTrue("n024" in world.parts)
    }

    @Test
    fun `Squad · a man who runs or has fallen does not keep the squad remembering`() {
        val ways = listOf<(World) -> Unit>({ mindOf(it, it.foe(1)!!).out = true }, { it.foe(1)!!.hp = 0.0 }, { it.foe(1)!!.surrendered = true })
        for (leave in ways) {
            val trial = Trial(field(man(1, 100.0, 100.0), man(2, 110.0, 100.0)), listOf(1, 2))
            val squad = trial.squads.all.single()
            trial.notices(1, 150.0, 90.0)
            trial.step(10)
            leave(trial.world)
            trial.step()
            assertNotNull(squad.lastKnown)
            trial.think(2, Alarm.ROUTINE)
            trial.step()
            assertNull(squad.lastKnown)
            assertEquals(0, squad.combatTicks)
        }
    }
}
