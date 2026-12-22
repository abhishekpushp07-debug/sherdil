package app.sherdil.ai.squads

import app.sherdil.rules.Vec2
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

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
}
