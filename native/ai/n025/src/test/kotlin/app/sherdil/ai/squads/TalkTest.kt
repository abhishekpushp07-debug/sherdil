package app.sherdil.ai.squads

import app.sherdil.ai.senses.Notice
import app.sherdil.rules.Event
import app.sherdil.rules.Vec2
import kotlin.test.Test
import kotlin.test.assertEquals

class TalkTest {
    private fun shouters(trial: Trial) = trial.all<Shout>().map { (tick, shout) -> tick to shout.who }

    @Test
    fun `Squad · an alerted man shouts once`() {
        val trial = Trial(field(man(2, 100.0, 100.0), man(1, 200.0, 100.0), man(3, 100.0, 200.0)), listOf(1, 2), listOf(3))
        trial.step(3)
        trial.notices(1, 150.0, 90.0, Notice.SUSPICIOUS)
        trial.step(3)
        assertEquals(emptyList(), trial.all<Shout>())
        assertEquals(emptyList(), trial.all<Event.Noise>())

        trial.notices(1, 151.0, 91.0, Notice.ALERT)
        trial.step()
        val contact = Contact(Vec2(151.0, 91.0), seen = 6, message = 1)
        assertEquals(listOf(6L to Shout(who = 1, squad = 1, at = Vec2(200.0, 100.0), contact)), trial.all<Shout>())
        assertEquals(listOf(6L to Event.Noise(who = 1, at = Vec2(200.0, 100.0), radius = 25.0)), trial.all<Event.Noise>())

        // Staying alert, starting to fight and losing sight are the same alarm, also in a copy taken in the middle.
        for (run in listOf(trial.copy(), trial)) {
            run.step(10)
            run.notices(1, 152.0, 91.0)
            run.step(10)
            run.think(1, Alarm.LOST)
            run.step(10)
            run.notices(1, 153.0, 91.0)
            run.step(10)
            assertEquals(if (run === trial) 1 else 0, run.all<Shout>().size)
        }

        // Once he has calmed down, a new alarm is news again.
        trial.think(1, Alarm.ROUTINE)
        trial.step()
        trial.notices(1, 160.0, 91.0)
        trial.step()
        assertEquals(listOf(6L to 1L, 48L to 1L), shouters(trial))
        assertEquals(2, trial.all<Shout>().last().second.contact.message)

        // Two men in one tick give two shouts, in id order.
        val pair = Trial(field(man(9, 100.0, 100.0), man(4, 101.0, 100.0)), listOf(9, 4))
        pair.notices(9, 150.0, 90.0)
        pair.notices(4, 150.0, 90.0, Notice.ALERT)
        pair.step(5)
        assertEquals(listOf(0L to 4L, 0L to 9L), shouters(pair))

        // Shot dead in the tick of his alarm, dead before it, surrendered, or far from everything: he says nothing.
        val silent = Trial(field(man(1, 100.0, 100.0), man(2, 110.0, 100.0), man(3, 120.0, 100.0), man(4, 130.0, 100.0), man(5, 140.0, 100.0)))
        for (id in 1L..5L) silent.notices(id, 150.0, 90.0)
        silent.world.foe(1)!!.hp = 1.0
        silent.shots += 0L to 1L
        silent.world.foe(2)!!.hp = 0.0
        silent.world.foe(3)!!.surrendered = true
        silent.sense(4).far = true
        silent.step(5)
        assertEquals(1, silent.all<Event.Kill>().size)
        assertEquals(listOf(0L to 5L), shouters(silent))
    }
}
