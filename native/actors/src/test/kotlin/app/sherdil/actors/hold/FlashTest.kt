package app.sherdil.actors.hold

import app.sherdil.rules.Event
import app.sherdil.rules.EventKey
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.Weapon
import app.sherdil.rules.keyedEvents
import app.sherdil.rules.shootAt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FlashTest {
    @Test
    fun `Flash · a three-round burst lights three times and paused redraws add none`() {
        val world = duel()
        val recent = Recent(world.soldier.id)
        val lit = mutableSetOf<EventKey>()
        val fired = mutableListOf<EventKey>()
        world.stepUntil {
            fired += keyedEvents().filter { it.event is Event.Shot }.map { it.key }
            recent.observe(this, POUCH)
            val drawn = recent.flashes.toList()
            repeat(5) {
                recent.observe(this, POUCH)
                assertEquals(drawn, recent.flashes, "A paused redraw at tick $tick")
            }
            lit += drawn.map { it.id }
            fired.isNotEmpty() && soldier.gun!!.burstShots == 0
        }
        assertEquals(3, fired.size)
        assertEquals(fired.toSet(), lit)
        world.stepUntil(Input(holdFire = true)) {
            recent.observe(this, POUCH)
            recent.flashes.isEmpty()
        }
    }

    @Test
    fun `Flash · each flash stays for its own few ticks and then goes`() {
        val world = duel()
        val recent = Recent(world.soldier.id)
        val seen = mutableMapOf<EventKey, Int>()
        repeat(60) {
            Rules.BASE.step(world, Input())
            recent.observe(world, POUCH)
            for (flash in recent.flashes) seen.merge(flash.id, 1, Int::plus)
        }
        assertTrue(seen.size >= 6, "Two bursts at least")
        assertEquals(setOf(FLASH_TICKS), seen.values.toSet())
    }

    @Test
    fun `Flash · a frame that covers two ticks still shows every shot`() {
        val world = duel()
        val recent = Recent(world.soldier.id)
        val fired = mutableSetOf<EventKey>()
        val drawn = mutableSetOf<EventKey>()
        repeat(60) {
            Rules.BASE.step(world, Input())
            recent.observe(world, POUCH)
            fired += world.keyedEvents().filter { it.event is Event.Shot }.map { it.key }
            if (world.tick % 2 == 0L) drawn += recent.flashes.map { it.id }
        }
        assertTrue(fired.map { it.tick % 2 }.toSet().size == 2, "Shots fell on odd and on even ticks")
        assertEquals(fired, drawn)
    }

    @Test
    fun `Flash · a gun he lets go of takes its flash with it`() {
        val world = duel()
        val recent = Recent(world.soldier.id)
        world.stepUntil {
            recent.observe(this, POUCH)
            recent.flashes.isNotEmpty()
        }
        Rules.BASE.step(world, Input(drop = true))
        recent.observe(world, POUCH)
        assertEquals(1, recent.sinceShot)
        assertEquals(emptyList(), recent.flashes)
    }

    @Test
    fun `Flash · two rounds on one tick make two flashes`() {
        val world = duel()
        val twice = Rules.BASE.with(Stage.FIRE) {
            repeat(2) { _ -> shootAt(it, it.soldier, Weapon.SMG, it.foes[0], chance = 1.0) }
        }
        val recent = Recent(world.soldier.id)
        twice.step(world, Input(holdFire = true))
        repeat(2) { recent.observe(world, POUCH) }
        assertEquals(2, recent.flashes.map { it.id }.toSet().size)
        assertEquals(listOf(0L, 0L), recent.flashes.map { it.id.tick })
    }

    @Test
    fun `Flash · the soldier and a foe who fire together each light only their own gun`() {
        val world = duel()
        val shotTick = world.copy().stepUntil { events.any { it is Event.Shot } } - 1L
        val rules = hitOnTick(shotTick)
        val his = Recent(world.soldier.id)
        val foes = Recent(world.foes[0].id)
        world.stepUntil(rules = rules) { tick > shotTick }
        for (recent in listOf(his, foes, his, foes)) recent.observe(world, POUCH)
        assertEquals(listOf(world.soldier.id to Weapon.INSAS), his.flashes.map { it.shot.who to it.shot.weapon })
        assertEquals(listOf(world.foes[0].id to Weapon.PISTOL), foes.flashes.map { it.shot.who to it.shot.weapon })
        assertEquals(2, (his.flashes + foes.flashes).map { it.id }.toSet().size)
    }

    @Test
    fun `Flash · a finished world keeps its last events and lights nothing new`() {
        val world = duel()
        val shotTick = world.copy().stepUntil { events.any { it is Event.Shot } } - 1L
        world.soldier.hp = 1.0
        val rules = hitOnTick(shotTick).with(Stage.FIRE) {
            // The hit above leaves him no chance to fire, so his last round leaves here.
            if (it.tick == shotTick) shootAt(it, it.soldier, Weapon.INSAS, it.foes[0], chance = 1.0)
        }
        val recent = Recent(world.soldier.id)
        world.stepUntil(rules = rules) {
            recent.observe(this, POUCH)
            status == Status.LOST
        }
        val last = recent.flashes.toList()
        assertEquals(1, last.size)
        repeat(30) {
            rules.step(world, Input())
            recent.observe(world, POUCH)
            assertTrue(world.events.any { it is Event.Shot })
            assertEquals(last, recent.flashes)
        }
    }
}
