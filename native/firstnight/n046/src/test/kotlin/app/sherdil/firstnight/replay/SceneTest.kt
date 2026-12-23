package app.sherdil.firstnight.replay

import app.sherdil.firstnight.ARMOURY_DOOR
import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.FirstNight
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Slot
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import app.sherdil.rules.plus
import app.sherdil.rules.shootAt
import app.sherdil.save.Played
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val CLOSES = 60L

/** Two small scenes on the map of the first night, with all its rules and one of its own men. */
class SceneTest {
    private val night = FirstNight.mission

    /** One guard stands there and cannot fall, and neither can he. */
    private fun Rules.scene(soldier: Vec2, foe: Vec2) = with(Stage.INPUT) { world ->
        if (world.tick == 0L) {
            world.soldier.pos = soldier
            world.foes.single { it.id == 101L }.pos = foe
            world.foes.single { it.id == 102L }.hp = 0.0
        }
        world.soldier.hp = 100.0
        world.foe(101)?.hp = 1e6
    }

    /**
     * Nothing in the game closes a door yet, so a rule of this test does. The door is a wall of a hut: it stops the rounds
     * of an INSAS and of a pistol. A round of an AK goes through and loses force, so for that one it is no shelter.
     */
    @Test
    fun `Door · closed before the next shot it stops that round both ways, live and played again`() {
        val door = night.scenario.cover.single { it.id == ARMOURY_DOOR }
        val rounds = mutableListOf<Triple<Long, Weapon, Event.Shot>>()
        val rules = FirstNight.rules.scene(Vec2(54.3, 95.0), Vec2(54.3, 86.0)).with(Stage.INPUT) { world ->
            if (world.tick == 0L) world.removeCover(ARMOURY_DOOR)
            if (world.tick == CLOSES) world.addCover(CoverKind.HUT_WALL, door.shape)
        }.with(Stage.FIRE) { world ->
            // On top of what both do by themselves, one certain round of each gun from each side, just before and just after.
            if (world.tick in CLOSES - 1..CLOSES) {
                val foe = checkNotNull(world.foe(101))
                for (weapon in listOf(Weapon.INSAS, Weapon.PISTOL, Weapon.AK)) {
                    for ((from, to) in listOf(world.soldier to foe, foe to world.soldier)) {
                        val before = world.events.size
                        shootAt(world, from, weapon, to, chance = 1.0)
                        rounds += Triple(world.tick, weapon, world.events.drop(before).first() as Event.Shot)
                        val hits = world.events.drop(before).filterIsInstance<Event.Hit>()
                        val open = world.tick < CLOSES
                        assertEquals(if (open || weapon == Weapon.AK) 1 else 0, hits.size, "$weapon of ${from.id} at tick ${world.tick}")
                        if (hits.isEmpty()) {
                            val stop = world.events.drop(before).filterIsInstance<Event.Impact>().single().at
                            assertEquals((door.shape as Shape.Box).y, stop.y, 0.31, "It stops in the door")
                        }
                    }
                }
            }
        }
        val live = mutableListOf<List<Event>>()
        val attempt = Attempt(night, rules, seed = 1)
        val log = attempt.record(touches = List(CLOSES.toInt() + 60) { Input() }.iterator(), seen = { live += it.events.toList() })
        assertEquals(Status.PLAYING, attempt.world.status)
        val own = live.withIndex().filter { (_, events) -> events.any { it is Event.Shot && it.who == 0L } }.map { it.index.toLong() }
        assertTrue(own.any { it < CLOSES - 1 }, "He never fired by himself while the door was open: $own")
        assertTrue(own.none { it > CLOSES }, "He fires at a man behind a closed door: $own")
        assertTrue(live.drop(CLOSES.toInt() + 1).flatten().none { it is Event.Hit && it.weapon != Weapon.AK })
        assertEquals(12, rounds.size)

        val again = mutableListOf<List<Event>>()
        val played = assertIs<Played.Done>(night.play(logs, log.sent(), rules = rules, afterTick = { again += it.events.toList() }))
        assertNull(played.wrong)
        assertEquals(live, again)
        assertEquals(attempt.world.fingerprint(), played.world.fingerprint())
    }

    private class Aimed(val aim: List<Any?>, val shots: List<Event>)

    private fun World.aimed() = Aimed(
        soldier.aim.let { listOf(it.target, it.settledOn, it.settledGun, it.settle, soldier.gun?.serial, soldier.gun?.rounds, soldier.gun?.bloom, soldier.hand) },
        events.filter { it is Event.Shot && it.who == soldier.id },
    )

    /** The AK beside the east spot goes on his back while the INSAS is in his hands. */
    @Test
    fun `Pickup · a rifle that goes on his back changes nothing about the one he aims, on whatever tick he takes it`() {
        val ak = night.scenario.items.single { it.id == 316L }
        val rules = FirstNight.rules.scene(ak.pos + Vec2(0.0, 1.0), ak.pos + Vec2(0.0, 18.0))
        fun play(takes: Int?): Pair<List<Aimed>, World> {
            val attempt = Attempt(night, rules, seed = 1)
            val ticks = List(90) { tick ->
                attempt.step(Input(take = 316L.takeIf { tick == takes }))
                attempt.world.aimed()
            }
            return ticks to attempt.world
        }
        val (plain, _) = play(takes = null)
        val first = plain.indexOfFirst { it.shots.isNotEmpty() }
        assertTrue(first in 1..60, "He never fires here")
        for (tick in 1..first + 10) {
            val (ticks, world) = play(tick)
            assertEquals(Weapon.AK, world.soldier[Slot.LONG1]?.weapon, "Taken at tick $tick")
            assertEquals(plain.map { it.aim }, ticks.map { it.aim }, "Taken at tick $tick")
            assertEquals(plain.map { it.shots }, ticks.map { it.shots }, "Taken at tick $tick")
        }
    }
}
