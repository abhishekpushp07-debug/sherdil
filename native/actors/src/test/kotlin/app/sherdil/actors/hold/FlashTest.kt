package app.sherdil.actors.hold

import app.sherdil.rules.Event
import app.sherdil.rules.EventKey
import app.sherdil.rules.Gun
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.SUPPRESSOR
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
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
            recent.observe(this)
            val drawn = recent.flashes.toList()
            repeat(5) {
                recent.observe(this)
                assertEquals(drawn, recent.flashes, "A paused redraw at tick $tick")
            }
            lit += drawn.map { it.id }
            fired.isNotEmpty() && soldier.gun!!.burstShots == 0
        }
        assertEquals(3, fired.size)
        assertEquals(fired.toSet(), lit)
        world.stepUntil(Input(holdFire = true)) {
            recent.observe(this)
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
            recent.observe(world)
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
            recent.observe(world)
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
            recent.observe(this)
            recent.flashes.isNotEmpty()
        }
        Rules.BASE.step(world, Input(drop = true))
        recent.observe(world)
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
        repeat(2) { recent.observe(world) }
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
        for (recent in listOf(his, foes, his, foes)) recent.observe(world)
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
            recent.observe(this)
            status == Status.LOST
        }
        val last = recent.flashes.toList()
        assertEquals(1, last.size)
        repeat(30) {
            rules.step(world, Input())
            recent.observe(world)
            assertTrue(world.events.any { it is Event.Shot })
            assertEquals(last, recent.flashes)
        }
    }

    @Test
    fun `Flash · a suppressed shot shows no flash, and the gun aims and kicks as after a loud one`() {
        for (weapon in Weapon.entries.filter { it.firstMode != null && Gun(1, it).takes(SUPPRESSOR) }) {
            val world = duel().also { it.arm(weapon) }
            world.soldier.gun!!.attachments += SUPPRESSOR
            val (quiet, loud) = List(2) { Recent(world.soldier.id) }
            var shots = 0
            var kills = 0
            repeat(500) {
                // He aims down at a crouched man. The last round kills, and then only the shot knows where he aimed.
                world.foes[0].stance = Stance.CROUCH
                if (shots == 3) world.foes[0].hp = minOf(world.foes[0].hp, 1.0)
                Rules.BASE.step(world, Input())
                quiet.observe(world)
                // The same tick once more, as if every shot had flashed.
                world.events.replaceAll { if (it is Event.Shot) it.copy(flash = true) else it }
                loud.observe(world)
                val at = "$weapon on tick ${world.tick}"
                assertEquals(emptyList(), quiet.flashes, at)
                assertEquals(loud.sinceShot, quiet.sinceShot, at)
                assertEquals(loud.aim(), quiet.aim(), at)
                assertEquals(loud.kick(), quiet.kick(), at)
                kills += world.events.count { it is Event.Kill }
                if (loud.sinceShot == 0L) {
                    shots++
                    assertTrue(loud.flashes.isNotEmpty(), at)
                }
            }
            assertEquals(1, kills, "$weapon after $shots shots")
        }
    }

    /**
     * No gun fires faster than every second tick yet, and then one flash is gone before the next round. So these rounds leave on
     * four ticks in a row, some of them through a suppressor.
     */
    @Test
    fun `Flash · quiet and loud rounds of one burst each keep to themselves`() {
        for (pattern in 1..14) {
            val world = duel().also { it.arm(Weapon.SMG) }
            val gun = world.soldier.gun!!
            fun loud(round: Int) = pattern shr round and 1 == 1
            val burst = Rules.BASE.with(Stage.FIRE) {
                val round = it.tick.toInt()
                gun.attachments = if (round < 4 && !loud(round)) listOf(SUPPRESSOR) else emptyList()
                if (round < 4) shootAt(it, it.soldier, Weapon.SMG, it.foes[0], chance = 1.0, gun = gun)
            }
            val recent = Recent(world.soldier.id)
            for (tick in 0..6) {
                burst.step(world, Input(holdFire = true))
                recent.observe(world)
                val lit = (0..3).filter { loud(it) && tick - it in 0 until FLASH_TICKS }.map { it.toLong() }
                assertEquals(lit, recent.flashes.map { it.id.tick }, "Loud rounds ${(0..3).filter(::loud)}, tick $tick")
                assertEquals(maxOf(0L, tick - 3L), recent.sinceShot)
            }
        }
    }
}
