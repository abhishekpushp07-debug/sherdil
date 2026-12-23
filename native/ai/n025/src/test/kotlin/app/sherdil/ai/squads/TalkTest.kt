package app.sherdil.ai.squads

import app.sherdil.ai.minds.Changed
import app.sherdil.ai.minds.Why
import app.sherdil.ai.senses.Heard
import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.Sense
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.Shape
import app.sherdil.rules.Stance
import app.sherdil.rules.Surface
import app.sherdil.rules.Vec2
import app.sherdil.rules.Zone
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.Test

class TalkTest {
    private fun pair() = Trial(field(man(1, 100.0, 100.0), man(2, 105.0, 100.0)), listOf(1, 2))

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

    @Test
    fun `Squad · a shout alerts mates within twenty five metres`() {
        // Man 1 shouts. The next four can hear him, and so can man 10, who is far from the fight. The others are too far, dead, surrendered or strangers.
        val trial = Trial(
            field(
                man(1, 100.0, 100.0), man(2, 124.0, 100.0), man(3, 125.0, 100.0), man(4, 115.0, 120.0), man(5, 100.0, 90.0),
                man(6, 126.0, 100.0), man(7, 100.0, 125.01), man(8, 100.0, 105.0), man(9, 105.0, 100.0), man(10, 95.0, 100.0), man(11, 100.0, 101.0),
            ),
            (1L..10L).toList(), listOf(11),
        )
        trial.world.foe(8)!!.hp = 0.0
        trial.world.foe(9)!!.surrendered = true
        trial.sense(10).far = true
        // A glimpse in this very tick does not count as knowing, so man 5 is told too.
        trial.saw(5, 0)
        trial.sense(5).aware = 20.0
        trial.notices(1, 150.0, 90.0)
        trial.step()
        val contact = Contact(Vec2(150.0, 90.0), seen = 0, message = 1)
        val hearers = (2L..5L) + 10L
        assertEquals(hearers.map { 0L to Told(contact, sender = 1, receiver = it, squad = 1, tick = 0) }, trial.all<Told>())
        assertEquals(listOf(1L) + hearers, (1L..11L).filter { trial.member(it).contact == contact })
        // His mind runs again once the director brings him near.
        trial.sense(10).far = false
        trial.step()
        assertEquals(hearers, (2L..11L).filter { trial.alarm(it) == Alarm.ALERT })
        assertEquals(setOf(70.0), hearers.map { trial.sense(it).aware }.toSet())

        // Nobody passes the shout on, so the man at 26 m, who is 2 m from a woken one, hears nothing. Nor does he later by walking up.
        trial.step(30)
        trial.world.foe(6)!!.pos = Vec2(110.0, 100.0)
        trial.step(30)
        assertEquals(1, trial.all<Shout>().size)
        assertEquals(Alarm.ROUTINE, trial.alarm(6))
        // A woken man who then sees the soldier for himself does shout.
        trial.notices(2, 155.0, 95.0, Notice.ALERT)
        trial.step()
        assertEquals(1, trial.all<Shout>().size)
        trial.notices(2, 155.0, 95.0)
        trial.step()
        assertEquals(listOf(0L to 1L, 63L to 2L), shouters(trial))

        // Whoever already fights keeps his own newer sighting and stays in the fight. Older knowledge gives way.
        val busy = Trial(field(man(1, 100.0, 100.0), man(2, 105.0, 100.0), man(3, 110.0, 100.0)), listOf(1, 2, 3))
        busy.step(9)
        for ((id, tick) in listOf(2L to 10L, 3L to 5L)) {
            busy.think(id, Alarm.COMBAT)
            busy.sense(id).aware = 100.0
            busy.saw(id, tick)
        }
        busy.notices(1, 150.0, 90.0)
        busy.step(2)
        assertEquals(listOf(3L), busy.all<Told>().map { it.second.receiver })
        assertEquals(listOf(Alarm.COMBAT, Alarm.COMBAT), listOf(busy.alarm(2), busy.alarm(3)))
        assertEquals(100.0, busy.sense(3).aware)

        // A vague sound, however fresh, gives way to a clear sighting.
        val vague = Trial(field(man(1, 100.0, 100.0), man(2, 105.0, 100.0)), listOf(1, 2))
        vague.step(10)
        vague.think(2, Alarm.ALERT)
        vague.sense(2).aware = 80.0
        vague.heard(2, 170.0, 60.0, tick = 10)
        vague.notices(1, 150.0, 90.0)
        vague.step()
        assertEquals(Contact(Vec2(150.0, 90.0), seen = 10, message = 1), vague.member(2).contact)
    }

    @Test
    fun `Squad · only high ground stops a shout`() {
        fun hears(zones: List<Zone> = emptyList(), cover: List<ScenarioCover> = emptyList(), stance: Stance = Stance.STAND): Boolean {
            // Both ways round must agree.
            val answers = listOf(1L to 2L, 2L to 1L).map { (from, to) ->
                val trial = Trial(field(man(1, 100.0, 100.0), man(2, 110.0, 100.0), zones = zones).copy(cover = cover), listOf(1, 2))
                trial.stance = stance
                trial.notices(from, 150.0, 90.0)
                trial.step()
                trial.member(to).contact != null
            }
            assertEquals(1, answers.toSet().size)
            return answers[0]
        }
        fun rise(x: Double, y: Double, w: Double, h: Double, metres: Double) = listOf(Zone(Shape.Box(x, y, w, h), Surface.GROUND, metres))

        assertEquals(true, hears())
        assertEquals(true, hears(cover = listOf(ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(105.0, 80.0, 1.0, 40.0)))))
        // A ridge one metre wide, next to one of them. Then a bank lower than their eyes when they kneel, and a hill beside the line.
        assertEquals(false, hears(rise(101.0, 80.0, 1.0, 40.0, 5.0)))
        assertEquals(true, hears(rise(101.0, 80.0, 1.0, 40.0, 1.5)))
        // A man who kneels or lies down is heard just as far.
        for (stance in Stance.entries) {
            assertEquals(true, hears(rise(101.0, 80.0, 1.0, 40.0, 1.5), stance = stance), "$stance")
            assertEquals(false, hears(rise(101.0, 80.0, 1.0, 40.0, 5.0), stance = stance), "$stance")
        }
        assertEquals(true, hears(rise(101.0, 101.0, 8.0, 40.0, 5.0)))
        // Both on top, then one at the edge of the high ground and the other below, then one hidden far behind the edge.
        assertEquals(true, hears(rise(90.0, 80.0, 40.0, 40.0, 5.0)))
        assertEquals(true, hears(rise(80.0, 80.0, 21.0, 40.0, 5.0)))
        assertEquals(false, hears(rise(80.0, 80.0, 28.0, 40.0, 5.0)))
    }

    @Test
    fun `Squad · nothing is shared without shout or radio`() {
        // Man 1 shouts. Man 2 is 40 m off, man 3 is a rifleman of another squad at 10 m, and man 4 is in earshot.
        val trial = Trial(field(man(1, 100.0, 100.0), man(2, 140.0, 100.0), man(3, 100.0, 110.0), man(4, 110.0, 100.0)), listOf(1, 2, 4), listOf(3))
        val (own, other) = trial.squads.all.toList()

        // Being alarmed is not telling: a suspicion says nothing to anybody.
        trial.notices(1, 150.0, 280.0, Notice.SUSPICIOUS)
        trial.step()
        assertNull(own.lastKnown)

        trial.notices(1, 150.0, 280.0)
        trial.step()
        val contact = Contact(Vec2(150.0, 280.0), seen = 1, message = 1)
        // The soldier runs on in full view for 30 s. Without a new shout the squad still has the old place.
        repeat(900) {
            trial.world.soldier.pos = Vec2(150.0 + it / 30.0, 280.0)
            trial.saw(1, trial.world.tick)
            trial.step()
            assertEquals(contact, own.lastKnown)
            assertEquals(listOf(contact, null, null, contact), (1L..4L).map { id -> trial.member(id).contact })
            assertNull(other.lastKnown)
        }
        assertEquals(listOf(Alarm.ROUTINE, Alarm.ROUTINE), listOf(trial.alarm(2), trial.alarm(3)))
        assertEquals(listOf(4L), trial.all<Told>().map { it.second.receiver })

        // The next shout replaces it, also when there is nobody near enough to hear.
        trial.notices(2, 175.0, 270.0)
        trial.step()
        assertEquals(Contact(Vec2(175.0, 270.0), seen = 902, message = 2), own.lastKnown)
        assertEquals(contact, trial.member(1).contact)
    }

    @Test
    fun `Squad · news does not run down a line of men`() {
        val trial = Trial(field(man(1, 100.0, 100.0), man(2, 120.0, 100.0), man(3, 140.0, 100.0)), listOf(1, 2, 3))
        trial.notices(1, 150.0, 90.0)
        trial.step(30)
        // The minds report every man who turns alert, also this one, who was only told.
        assertEquals(listOf(1L to 2L), trial.all<Changed>().map { (tick, change) -> tick to change.who }.filter { it.second != 1L })
        assertEquals(listOf(0L to 1L), shouters(trial))
        assertEquals(listOf(2L), trial.all<Told>().map { it.second.receiver })
        assertEquals(listOf(Alarm.ALERT, Alarm.ROUTINE), listOf(trial.alarm(2), trial.alarm(3)))
        assertNull(trial.member(3).contact)
    }

    @Test
    fun `Squad · a clear place replaces a vague one`() {
        // Man 3 sees the soldier and reports by radio. Before that arrives, man 1 hears a sound elsewhere and shouts.
        val trial = Trial(
            field(man(1, 100.0, 100.0, FoeKind.RADIOWALA), man(2, 110.0, 100.0), man(3, 200.0, 100.0, FoeKind.RADIOWALA)), listOf(1, 2), listOf(3),
        )
        trial.notices(3, 150.0, 90.0)
        trial.step(10)
        trial.notices(1, 170.0, 60.0, Notice.ALERT, Why.HEARD)
        trial.step(50)
        val vague = trial.member(2).contact
        assertEquals(listOf(Vec2(170.0, 60.0), 10L, 15.0), listOf(vague?.place, vague?.seen, vague?.blur))
        trial.step()
        for (contact in listOf(trial.member(1).contact, trial.member(2).contact, trial.squads.all.first().lastKnown)) {
            assertEquals(listOf(Vec2(150.0, 90.0), 0L, 0.0), listOf(contact?.place, contact?.seen, contact?.blur))
        }
    }

    @Test
    fun `Squad · news waits for a man who has not thought about it yet`() {
        val trial = Trial(field(man(1, 100.0, 100.0, FoeKind.RADIOWALA), man(2, 200.0, 100.0, FoeKind.RADIOWALA)), listOf(1), listOf(2))
        trial.notices(1, 150.0, 90.0)
        trial.step(61)
        val told = trial.all<Told>().single().second.contact
        // He was told, and in the same moment the fight moved far away from him.
        trial.sense(2).far = true
        trial.step(5)
        assertEquals(told, trial.member(2).contact)
        assertEquals(Alarm.ROUTINE, trial.alarm(2))
    }

    @Test
    fun `Squad · a man who calmed down only to suspicion shouts at the next alarm`() {
        // He is squad 2, so a shout that names the foe or a fixed squad shows.
        val trial = Trial(field(man(1, 250.0, 100.0), man(5, 100.0, 100.0)), listOf(1), listOf(5))
        trial.notices(5, 150.0, 90.0)
        trial.step()
        trial.think(5, Alarm.SUSPICIOUS)
        trial.step()
        trial.notices(5, 160.0, 90.0)
        trial.step()
        assertEquals(listOf(2L, 2L), trial.all<Shout>().map { it.second.squad })
    }

    @Test
    fun `Squad · a man who has shouted stays quiet when he is told`() {
        val trial = Trial(field(man(1, 100.0, 100.0), man(2, 110.0, 100.0)), listOf(1, 2))
        trial.notices(1, 150.0, 90.0)
        trial.step()
        trial.notices(2, 151.0, 90.0)
        trial.step()
        assertEquals(Contact(Vec2(151.0, 90.0), seen = 1, message = 2), trial.member(1).contact)
        trial.notices(1, 152.0, 90.0)
        trial.step()
        assertEquals(listOf(1L, 2L), trial.all<Shout>().map { it.second.who })
    }

    @Test
    fun `Squad · two shouts at once tell a mate once`() {
        val trial = Trial(field(man(1, 100.0, 100.0), man(2, 110.0, 100.0), man(3, 105.0, 105.0)), listOf(1, 2, 3))
        trial.notices(1, 150.0, 90.0)
        trial.notices(2, 151.0, 90.0)
        trial.step()
        assertEquals(listOf(3L to 1L), trial.all<Told>().map { it.second.receiver to it.second.contact.message })
        assertEquals(1, trial.member(3).contact?.message)
    }

    @Test
    fun `Squad · a man who was told shouts once he is sure`() {
        val trial = pair()
        trial.notices(1, 150.0, 90.0)
        trial.step(3)
        trial.notices(2, 152.0, 90.0, why = Why.CONFIRMED)
        trial.step()
        assertEquals(listOf(1L, 2L), trial.all<Shout>().map { it.second.who })
    }

    @Test
    fun `Squad · a shout tells what alarmed him and not an older place`() {
        // He once saw the soldier elsewhere, and now hears him.
        val ears = pair()
        ears.step(10)
        ears.saw(1, 2)
        Sense::class.java.getDeclaredField("lastSeen").apply { isAccessible = true }.set(ears.sense(1), Vec2(50.0, 50.0))
        ears.notices(1, 170.0, 60.0, Notice.ALERT, Why.HEARD)
        ears.step()
        assertEquals(Vec2(170.0, 60.0), ears.all<Shout>().single().second.contact.place)

        // He once heard something vague, and now sees the soldier.
        val eyes = pair()
        eyes.step(10)
        eyes.heard(1, 170.0, 60.0, tick = 2)
        eyes.notices(1, 150.0, 90.0)
        eyes.step()
        assertEquals(Contact(Vec2(150.0, 90.0), seen = 10, message = 1), eyes.all<Shout>().single().second.contact)
    }

    @Test
    fun `Squad · news waits in the second alarm as in the first`() {
        val trial = Trial(field(man(1, 100.0, 100.0, FoeKind.RADIOWALA), man(2, 200.0, 100.0, FoeKind.RADIOWALA)), listOf(1), listOf(2))
        trial.notices(1, 150.0, 90.0)
        trial.step(63)
        assertEquals(Alarm.ALERT, trial.alarm(2))
        for (id in 1L..2L) trial.think(id, Alarm.ROUTINE)
        trial.step(2)
        assertEquals(null, trial.member(2).contact)

        trial.notices(1, 160.0, 90.0)
        trial.step(61)
        trial.sense(2).far = true
        trial.step(5)
        assertEquals(160.0, trial.member(2).contact?.place?.x)
    }

    @Test
    fun `Squad · newer news replaces older news even when it is vague`() {
        val trial = pair()
        trial.notices(1, 150.0, 90.0)
        trial.step(20)
        trial.think(2, Alarm.ROUTINE)
        trial.step()
        trial.notices(2, 170.0, 60.0, Notice.ALERT, Why.HEARD)
        trial.step()
        assertEquals(listOf(170.0, 170.0), trial.squads.all.single().members.map { it.contact?.place?.x })
        assertEquals(170.0, trial.squads.all.single().lastKnown?.place?.x)
    }

    @Test
    fun `Squad · vague news stays vague and old for everyone who is told`() {
        val trial = Trial(
            field(man(1, 100.0, 100.0), man(2, 105.0, 100.0, FoeKind.RADIOWALA), man(3, 100.0, 200.0, FoeKind.SARDAR)),
            listOf(1, 2), listOf(3),
        )
        trial.step(10)
        trial.notices(1, 170.0, 60.0, Notice.ALERT, Why.HEARD)
        trial.step(70)
        for (id in listOf(2L, 3L)) {
            assertEquals(listOf(10L, 15.0), trial.member(id).contact?.run { listOf(seen, blur) })
            assertEquals(listOf(Vec2(170.0, 60.0), 15.0), trial.sense(id).heard?.run { listOf(at, blur) })
        }
    }

    @Test
    fun `Squad · a far man keeps the news when the man who shouted dies`() {
        val trial = Trial(field(man(1, 100.0, 100.0), man(2, 105.0, 100.0)), listOf(1, 2))
        trial.sense(2).far = true
        trial.notices(1, 150.0, 90.0)
        trial.step()
        assertEquals(150.0, trial.member(2).contact?.place?.x)
        trial.world.foe(1)!!.hp = 0.0
        trial.step(5)
        assertEquals(150.0, trial.member(2).contact?.place?.x)
        assertEquals(150.0, trial.squads.all.single().lastKnown?.place?.x, "His squad does not forget before he does")
    }

    @Test
    fun `Squad · a squad that nobody told knows nothing`() {
        val trial = Trial(field(man(1, 100.0, 100.0, FoeKind.RADIOWALA), man(2, 200.0, 100.0, FoeKind.RADIOWALA), man(3, 210.0, 200.0)), listOf(1), listOf(2), listOf(3))
        trial.notices(1, 150.0, 90.0)
        trial.step(61)
        assertEquals(listOf(true, true, false), trial.squads.all.map { it.lastKnown != null })
    }

    @Test
    fun `Squad · a vague report about the moment in which he saw the soldier himself does not lead him`() {
        val trial = Trial(field(man(1, 100.0, 100.0), man(2, 105.0, 100.0)), listOf(1, 2))
        trial.step(10)
        // Both notice him in the same tick. Man 1 only hears him, and man 2 has a glimpse too short to alarm him.
        trial.think(2, Alarm.SUSPICIOUS)
        trial.saw(2, trial.world.tick)
        trial.sense(2).aware = 40.0
        trial.notices(1, 170.0, 60.0, Notice.ALERT, Why.HEARD)
        trial.step()
        assertEquals(listOf(2L), trial.all<Told>().map { it.second.receiver })
        assertNull(trial.sense(2).heard)
    }
}
