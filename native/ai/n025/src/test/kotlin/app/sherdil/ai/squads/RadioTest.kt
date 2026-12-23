package app.sherdil.ai.squads

import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.senses.Heard
import app.sherdil.rules.Cause
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class RadioTest {
    /**
     * Man 1 shouts at tick 0. His radio man 2 hears him, but his mate 3 and his Sardar 4 are too far off.
     * In squad two the radio man 5 has mate 6 beside him and mate 7 too far off. Squad three has no radio.
     */
    private fun alarm(radio: Double = 110.0) = Trial(
        field(
            man(1, 100.0, 100.0), man(2, radio, 100.0, FoeKind.RADIOWALA), man(3, 140.0, 100.0), man(4, 170.0, 100.0, FoeKind.SARDAR),
            man(5, 100.0, 200.0, FoeKind.RADIOWALA), man(6, 110.0, 200.0), man(7, 140.0, 200.0),
            man(8, 200.0, 200.0),
        ),
        listOf(1, 2, 3, 4), listOf(5, 6, 7), listOf(8),
    ).also { it.notices(1, 150.0, 90.0) }

    private fun learned(trial: Trial) = trial.all<Told>().map { (tick, told) -> tick to told.receiver }
    private fun sent(trial: Trial) = trial.all<Radio>().map { (tick, radio) -> Triple(tick, radio.sender, radio.stage) }

    @Test
    fun `Squad · radio news needs a living radio man`() {
        val trial = alarm()
        trial.step(60)
        assertEquals(listOf(0L to 2L), learned(trial))
        // A copy taken with the report in the air plays on in the same way, and the report is part of the state.
        val copy = trial.copy()
        assertEquals(trial.world.fingerprint(), copy.world.fingerprint())
        val silenced = trial.copy()
        Squads.of(silenced.world).messages.clear()
        assertNotEquals(trial.world.fingerprint(), silenced.world.fingerprint())
        copy.step(20)
        assertEquals(listOf(4L, 5L, 6L), copy.all<Told>().map { it.second.receiver })

        // Nobody echoes it: 30 s later there has been one report, and one shout to pass it on.
        trial.step(900)
        assertEquals(copy.log.toList(), trial.log.filter { it.first in 60..79 })
        assertEquals(listOf(Triple(0L, 2L, RadioStage.START), Triple(60L, 2L, RadioStage.DONE)), sent(trial))
        val place = Vec2(150.0, 90.0)
        val report = Contact(place, seen = 0, message = 2)
        val relay = Contact(place, seen = 0, message = 3)
        assertEquals(
            listOf(
                Told(Contact(place, 0, 1), sender = 1, receiver = 2, squad = 1, tick = 0),
                Told(report, sender = 2, receiver = 4, squad = 1, tick = 60),
                Told(report, sender = 2, receiver = 5, squad = 2, tick = 60),
                Told(relay, sender = 5, receiver = 6, squad = 2, tick = 60),
            ),
            trial.all<Told>().map { it.second },
        )
        assertEquals(Shout(who = 5, squad = 2, at = Vec2(100.0, 200.0), relay, relays = 2), trial.all<Shout>().last().second)
        assertEquals(2, trial.all<Shout>().size)
        val (own, other, deaf) = trial.squads.all.toList()
        assertEquals(1, own.lastKnown?.message)
        assertEquals(report, other.lastKnown)
        assertNull(deaf.lastKnown)
        assertEquals(listOf(4L, 5L, 6L), (3L..8L).filter { trial.alarm(it) == Alarm.ALERT })

        // Any hit on the sender starts his two seconds again, also one that his vest stops and one in the last tick.
        for (hit in listOf(1L, 30L, 59L, 60L)) {
            val struck = alarm()
            struck.shots += hit to 2L
            struck.step(200)
            assertEquals(listOf(0L to 2L, hit + 60 to 4L, hit + 60 to 5L, hit + 60 to 6L), learned(struck))
        }
        val vest = alarm()
        vest.others += 30L to Event.Hit(
            who = 0, target = 2, at = Vec2(110.0, 100.0), damage = 0.0, Cause.BULLET, from = Vec2(150.0, 290.0), Weapon.INSAS, gun = null, head = false,
        )
        vest.shots += 40L to 1L
        vest.step(200)
        assertEquals(listOf(0L to 2L, 90L to 4L, 90L to 5L, 90L to 6L), learned(vest))

        // The receiver hears something vague while the report is on its way. He still learns the clear sighting and passes it on.
        val noisy = alarm()
        noisy.step(30)
        noisy.think(5, Alarm.ALERT)
        noisy.sense(5).aware = 80.0
        noisy.heard(5, 170.0, 60.0, tick = 30)
        noisy.step(31)
        assertEquals(listOf(0L to 2L, 60L to 4L, 60L to 5L, 60L to 6L), learned(noisy))

        // Dead before the alarm, killed while he sends or in the very tick it would arrive, or surrendered: nothing gets out.
        val dead = alarm()
        dead.world.foe(2)!!.hp = 0.0
        dead.step(200)
        assertEquals(emptyList(), learned(dead))
        for (tick in listOf(30L, 59L, 60L)) {
            val killed = alarm()
            killed.shots += tick to 2L
            killed.step(tick.toInt())
            killed.world.foe(2)!!.hp = 1.0
            killed.step(200)
            assertEquals(listOf(0L to 2L), learned(killed))
            assertEquals(1, sent(killed).size)
        }
        val gaveUp = alarm()
        gaveUp.step(30)
        gaveUp.world.foe(2)!!.surrendered = true
        gaveUp.step(200)
        assertEquals(listOf(0L to 2L), learned(gaveUp))

        // A radio man who missed the shout has nothing to send. The receiver needs a living radio man as well.
        val missed = alarm(radio = 126.0)
        missed.step(200)
        assertEquals(emptyList(), sent(missed))
        val deafened = alarm()
        deafened.world.foe(5)!!.hp = 0.0
        deafened.step(200)
        assertEquals(listOf(0L to 2L, 60L to 4L), learned(deafened))
    }

    @Test
    fun `Squad · one radio at a time speaks for the squad`() {
        fun pair() = Trial(
            field(
                man(1, 100.0, 100.0, FoeKind.SARDAR), man(2, 110.0, 100.0, FoeKind.RADIOWALA), man(3, 105.0, 100.0),
                man(5, 100.0, 200.0, FoeKind.SARDAR),
            ),
            listOf(1, 2, 3), listOf(5),
        ).also { it.notices(3, 150.0, 90.0) }
        val both = pair()
        both.step(900)
        assertEquals(listOf(Triple(0L, 2L, RadioStage.START), Triple(60L, 2L, RadioStage.DONE)), sent(both))

        // The Sardar also knows, so when the radio man falls he starts from the beginning.
        val fallen = pair()
        fallen.world.foe(2)!!.hp = 1.0
        fallen.shots += 30L to 2L
        fallen.step(900)
        assertEquals(listOf(Triple(0L, 2L, RadioStage.START), Triple(30L, 1L, RadioStage.START), Triple(90L, 1L, RadioStage.DONE)), sent(fallen))

        // Two squads that see him in the same tick each report once, and neither answers the other.
        val crossed = pair()
        crossed.notices(5, 151.0, 90.0)
        crossed.step(900)
        assertEquals(listOf(2L, 5L), crossed.all<Radio>().filter { it.second.stage == RadioStage.DONE }.map { it.second.sender })
        assertEquals(2, crossed.all<Shout>().size)
    }

    @Test
    fun `Squad · every radio man who hears a report passes it on`() {
        // Two radios stand 20 m apart. Each has a rifleman whom only he can reach. Their ids must not matter.
        for ((radiowala, sardar) in listOf(5L to 6L, 6L to 5L)) {
            val trial = Trial(
                field(
                    man(1, 100.0, 100.0, FoeKind.RADIOWALA),
                    man(radiowala, 100.0, 200.0, FoeKind.RADIOWALA), man(sardar, 120.0, 200.0, FoeKind.SARDAR), man(7, 140.0, 200.0), man(8, 80.0, 200.0),
                ),
                listOf(1), listOf(5, 6, 7, 8),
            )
            trial.notices(1, 150.0, 90.0)
            trial.step(100)
            assertEquals(listOf(60L to 5L, 60L to 6L, 60L to 7L, 60L to 8L), learned(trial).sortedBy { it.second })
            assertEquals(listOf(1L, 5L, 6L), trial.all<Shout>().map { it.second.who })
        }
    }

    @Test
    fun `Squad · a man far from the fight hears but reports nothing`() {
        // The radio man of squad two is far away. The report reaches him, and he wakes his mate.
        val trial = alarm()
        trial.sense(5).far = true
        trial.step(200)
        assertEquals(listOf(0L to 2L, 60L to 4L, 60L to 5L, 60L to 6L), learned(trial))

        // Far away himself, the radio man hears the shout but sends nothing, not even a report he had begun.
        for (tick in listOf(0, 30)) {
            val silent = alarm()
            silent.step(tick)
            silent.sense(2).far = true
            silent.step(200)
            assertEquals(listOf(0L to 2L), learned(silent))
            assertEquals(if (tick == 0) 0 else 1, sent(silent).size)
        }
    }

    @Test
    fun `Squad · a report is finished before the radio man takes over`() {
        // The Sardar sees him first. The radio man joins in while the Sardar is on the air. Ids run against the ranks.
        val trial = Trial(
            field(man(1, 100.0, 100.0, FoeKind.RADIOWALA), man(2, 180.0, 100.0, FoeKind.SARDAR), man(5, 100.0, 250.0, FoeKind.SARDAR)),
            listOf(1, 2), listOf(5),
        )
        fun play(ticks: Int) = repeat(ticks) {
            trial.step()
            for ((tick, radio) in trial.all<Radio>()) {
                if (tick == trial.world.tick - 1) assertEquals(trial.world.foe(radio.sender)!!.pos, radio.at, "The call comes from where the sender stands")
            }
        }
        play(4)
        trial.notices(2, 150.0, 90.0)
        play(20)
        trial.notices(1, 160.0, 95.0)
        play(200)
        val radios = trial.all<Radio>()
        assertEquals(
            listOf(4L to 2L, 64L to 2L, 64L to 1L, 124L to 1L),
            radios.map { (tick, radio) -> tick to radio.sender },
        )
        assertEquals(listOf(4L, 4L, 24L, 24L), radios.map { it.second.contact.seen })
        assertEquals(listOf(150.0, 150.0, 160.0, 160.0), radios.map { it.second.contact.place.x })
    }

    @Test
    fun `Squad · the radio man goes first whatever his id`() {
        val trial = Trial(field(man(1, 100.0, 100.0, FoeKind.RADIOWALA), man(2, 105.0, 100.0, FoeKind.SARDAR), man(3, 110.0, 100.0)), listOf(1, 2, 3))
        trial.notices(3, 150.0, 90.0)
        trial.step()
        assertEquals(listOf(1L), trial.all<Radio>().map { it.second.sender })
    }

    @Test
    fun `Squad · a report keeps the place it began with`() {
        val trial = Trial(
            field(man(1, 110.0, 100.0), man(2, 100.0, 100.0, FoeKind.RADIOWALA), man(5, 100.0, 250.0, FoeKind.SARDAR)),
            listOf(1, 2), listOf(5),
        )
        trial.notices(1, 150.0, 90.0)
        trial.step(20)
        trial.think(1, Alarm.ROUTINE)
        trial.step()
        trial.notices(1, 160.0, 90.0)
        trial.step(41)
        assertEquals(150.0, trial.member(5).contact?.place?.x)
        assertEquals(160.0, trial.member(2).contact?.place?.x)
    }

    @Test
    fun `Squad · every fact of a report on its way is part of the state`() {
        val trial = Trial(field(man(2, 100.0, 100.0, FoeKind.RADIOWALA)), listOf(2))
        trial.notices(2, 150.0, 90.0)
        trial.step()
        val whole = trial.squads.messages.single()
        val prints = listOf(whole, whole.copy(sender = 9), whole.copy(due = whole.due + 1), whole.copy(sent = whole.sent + 1)).map {
            trial.squads.messages[0] = it
            trial.world.fingerprint()
        }
        assertEquals(4, prints.toSet().size)
    }

    @Test
    fun `Squad · a radio man who runs for an exit hears no report`() {
        val trial = Trial(field(man(1, 100.0, 100.0, FoeKind.RADIOWALA), man(2, 200.0, 100.0, FoeKind.RADIOWALA)), listOf(1), listOf(2))
        mindOf(trial.world, trial.world.foe(2)!!).out = true
        trial.notices(1, 150.0, 90.0)
        trial.step(70)
        assertEquals(1, trial.all<Radio>().count { it.second.stage == RadioStage.DONE })
        assertEquals(emptyList(), trial.all<Told>())
    }

    @Test
    fun `Squad · a suspicious man with a newer sound is still alarmed by an old report`() {
        val trial = Trial(field(man(1, 100.0, 100.0, FoeKind.RADIOWALA), man(2, 200.0, 100.0, FoeKind.RADIOWALA)), listOf(1), listOf(2))
        trial.notices(1, 150.0, 90.0)
        trial.step(30)
        trial.think(2, Alarm.SUSPICIOUS)
        trial.sense(2).heard = Heard(Vec2(210.0, 90.0), tick = 30, radius = 14.0, blur = 0.0)
        trial.sense(2).aware = 40.0
        trial.step(32)
        assertEquals(Vec2(210.0, 90.0), trial.sense(2).heard?.at)
        assertEquals(Alarm.ALERT, trial.alarm(2))
    }

    @Test
    fun `Squad · a second report leads him on although the first came in after it began`() {
        val trial = Trial(
            field(man(1, 100.0, 100.0, FoeKind.RADIOWALA), man(2, 100.0, 160.0, FoeKind.RADIOWALA), man(3, 100.0, 250.0, FoeKind.SARDAR)),
            listOf(1), listOf(2), listOf(3),
        )
        trial.notices(1, 150.0, 90.0)
        trial.step(30)
        trial.notices(2, 170.0, 90.0)
        trial.step(32)
        assertEquals(150.0, trial.sense(3).heard?.at?.x)
        trial.step(30)
        assertEquals(170.0, trial.sense(3).heard?.at?.x)
    }
}
