package app.sherdil.ai.senses

import app.sherdil.rules.*
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

private const val WORLDS = 240
private const val HIDDEN_TICKS = 100
private const val MAP = 90.0

/** A crawl on wood carries 1.5 m, so nobody this far away can hear one. */
private const val OUT_OF_EARSHOT = 2.0

/**
 * Enemies never cheat. Two copies of one world differ only in where a hidden, silent soldier is and how he moves there.
 * Every enemy must know exactly the same in both.
 */
class HonestyTest {
    @Test
    fun `Honesty · a hidden silent soldier can go anywhere and no enemy knows`() {
        val tally = Tally()
        for (seed in 1L..WORLDS) Scene(seed).compareHidingPlaces(tally)
        tally.requireVariety()
    }

    @Test
    fun `Honesty · the same enemies do notice him in plain view`() {
        val tried = (1L..WORLDS).count { Scene(it).showHim() }
        assertTrue(tried >= WORLDS / 4, "Only $tried scenes put him in plain view")
    }

    @Test
    fun `Honesty · the same enemies do hear him run behind their backs`() {
        val tried = (1L..WORLDS).count { Scene(it).letThemHearHim() }
        assertTrue(tried >= WORLDS / 12, "Only $tried scenes let him run unseen near an enemy")
    }
}

/** What the scenes really contained, so that easy or empty ones cannot pass unnoticed. */
private class Tally {
    val kinds = mutableSetOf<FoeKind>()
    val weathers = mutableSetOf<Weather>()
    var scenes = 0
    var crawlSteps = 0
    var inGrass = 0
    var overlooked = 0
    var aware = 0
    var saw = 0
    var heard = 0
    var changed = 0

    fun requireVariety() {
        assertTrue(scenes >= WORLDS * 3 / 4, "Only $scenes scenes had places to hide")
        assertEquals(FoeKind.entries.toSet(), kinds)
        assertEquals(Weather.entries.toSet(), weathers)
        val counts = mapOf(
            "crawled steps" to crawlSteps, "hides in grass" to inGrass, "hides in view of far, sleeping or dead enemies" to overlooked,
            "enemies already aware" to aware, "enemies who saw him" to saw, "enemies who heard something" to heard,
            "ticks on which enemies learned or forgot something" to changed,
        )
        for ((what, count) in counts) assertTrue(count >= 50, "Only $count $what")
    }
}

private data class Hide(val at: Vec2, val stance: Stance)

/** A random place with walls, grass and enemies who already saw or heard the soldier. He has just disappeared. */
private class Scene(seed: Long) {
    private val rng = Rng(seed)
    private val turning = rng.below(2) == 0
    private val noises = List(12) {
        // The soldier can throw a stone, so a noise that is his need not come from where he is.
        val who = if (rng.below(3) == 0) FIRST_FOE + rng.below(FOES) else rng.pick(listOf(SOLDIER, STRANGER))
        rng.below(200).toLong() to Event.Noise(who, somewhere(), rng.pick(listOf(5.0, 12.0, 25.0, 80.0, 150.0)))
    }
    private val turned = Rules.BASE.with(Stage.AI) { world ->
        if (turning) for (foe in world.foes) foe.heading += if (foe.id % 2 == 0L) 0.05 else -0.03
    }
    private val quiet = turned.withSenses()
    private val noisy = turned
        .with(Stage.NOISE) { world -> noises.filter { it.first == world.tick }.mapTo(world.events) { it.second } }
        .withSenses()
    private val world = build().also(::liveThrough)
    private val hides = List(150) { Hide(somewhere(), rng.pick(Stance.entries)) }.filter { isHidden(world, it, still = true) }

    private fun somewhere() = Vec2(rng.between(2.0, MAP - 2), rng.between(2.0, MAP - 2))

    private fun build(): World {
        val zones = List(4) {
            val shape = Shape.Box(rng.between(0.0, MAP - 30), rng.between(0.0, MAP - 30), 30.0, 30.0)
            Zone(shape, if (it < 2) Surface.GRASS else Surface.WOOD, if (it == 3) 4.0 else 0.0)
        }
        val world = World(
            seed = 7, size = Size(MAP, MAP), soldier = Soldier(SOLDIER, somewhere(), Player.HP), nextId = FIRST_FOE,
            zones = if (rng.below(4) == 0) emptyList() else zones,
            weather = rng.pick(Weather.entries), lamps = List(rng.below(3)) { somewhere() },
        )
        repeat(FOES) {
            world.addFoe(rng.pick(FoeKind.entries), somewhere())
            world.foes.last().heading = rng.between(-PI, PI)
        }
        repeat(4 + rng.below(14)) {
            val at = somewhere()
            val shape = when (rng.below(3)) {
                0 -> Shape.Circle(at.x, at.y, rng.between(0.5, 3.0))
                1 -> Shape.Box(at.x, at.y, rng.between(4.0, 20.0), 0.5)
                else -> Shape.Box(at.x, at.y, 0.5, rng.between(4.0, 20.0))
            }
            world.addCover(rng.pick(CoverKind.entries), shape)
        }
        return world
    }

    /** They see him, hear him and some of them die or change before he goes. */
    private fun liveThrough(world: World) {
        val senses = Senses.of(world)
        for (foe in world.foes) with(senses[foe]) {
            base = rng.pick(listOf(0.0, 0.0, 20.0, 40.0))
            far = rng.below(6) == 0
            asleep = rng.below(6) == 0
            noticeFactor = rng.pick(listOf(1.0, 1.0, 0.5, 3.0, Double.POSITIVE_INFINITY))
        }
        val soldier = world.soldier
        if (rng.below(3) == 0) soldier[Slot.LONG0] = world.newGun(Weapon.INSAS)
        repeat(1 + rng.below(4)) {
            inFrontOf(rng.pick(world.foes)).let { if (it in world.size) soldier.pos = it }
            val input = Input(rng.between(-1.0, 1.0), rng.between(-1.0, 1.0), sprint = rng.below(3) == 0, stance = rng.pick(Stance.entries))
            repeat(5 + rng.below(25)) { noisy.step(world, input) }
        }
        rng.pick(world.foes).hp = 0.0
        rng.pick(world.foes).surrendered = true
        soldier[Slot.LONG0] = null
        soldier.action = null
        soldier.change = null
        soldier.gait = Gait.STILL
        soldier.velocity = Vec2(0.0, 0.0)
    }

    private fun inFrontOf(foe: Foe) = foe.pos + forward(foe.heading) * rng.between(3.0, 20.0)

    private fun World.watchers() = foes.filter {
        val sense = Senses.of(this)[it]
        it.hp > 0.0 && !it.surrendered && !sense.far && !sense.asleep && sense.noticeFactor.isFinite()
    }

    /** The rules decide what can be seen. A foe who turns may face any way, so he is asked as if he looked straight at him. */
    private fun isHidden(world: World, hide: Hide, still: Boolean): Boolean {
        val man = Soldier(SOLDIER, hide.at, Player.HP).also { it.stance = hide.stance }
        // A tiny push that meets nothing means he does not touch a wall.
        if (slide(world, hide.at, Vec2(1e-6, 0.0)).bumped) return false
        if (world.foes.any { distance(it.pos, hide.at) <= OUT_OF_EARSHOT }) return false
        val inGrass = still && hide.stance == Stance.PRONE && world.terrain.surface(hide.at) == Surface.GRASS
        return world.watchers().none { foe -> sees(world, foe, man) && !(inGrass && distance(foe.pos, hide.at) > 8.0) }
    }

    private fun sees(world: World, foe: Foe, man: Soldier): Boolean {
        val heading = foe.heading
        if (turning) foe.heading = headingOf(man.pos - foe.pos)
        return canSee(world, foe, man).also { foe.heading = heading }
    }

    private fun World.put(hide: Hide) = also {
        soldier.pos = hide.at
        soldier.stance = hide.stance
    }

    fun compareHidingPlaces(tally: Tally) {
        if (hides.size < 3) return
        val staying = world.copy().put(hides[0])
        val crawlHides = hides.filter { it.stance == Stance.PRONE && isHidden(world, it, still = false) }
        val crawls = rng.below(2) == 0 && crawlHides.isNotEmpty()
        val moving = world.copy().put(if (crawls) rng.pick(crawlHides) else hides[1])
        tally.add(staying)
        tally.scenes++
        var way = rng.between(-PI, PI)
        repeat(HIDDEN_TICKS) { tick ->
            var push = Vec2(0.0, 0.0)
            if (crawls) {
                val at = moving.soldier.pos
                if (tick % 40 == 0) way = rng.between(-PI, PI)
                repeat(8) { if (!staysHidden(moving, at + forward(way) * 0.1)) way += PI / 4 }
                if (staysHidden(moving, at + forward(way) * 0.1)) push = forward(way)
            } else if (tick % 7 == 0) {
                val hide = rng.pick(hides)
                moving.put(hide)
                if (hide.stance == Stance.PRONE && moving.terrain.surface(hide.at) == Surface.GRASS) tally.inGrass++
                if (moving.foes.any { sees(moving, it, moving.soldier) }) tally.overlooked++
            }
            val before = known(staying)
            noisy.step(staying, Input())
            noisy.step(moving, Input(push.x, push.y))
            if (crawls) check(staysHidden(moving, moving.soldier.pos)) { "The test let him crawl into view" }
            tally.crawlSteps += moving.events.count { it is Event.Step }
            if (known(staying) != before) tally.changed++
            requireSameMinds(staying, moving, if (crawls) "crawled" else "changed his hiding place")
        }
    }

    private fun staysHidden(world: World, at: Vec2) = isHidden(world, Hide(at, Stance.PRONE), still = false)

    private fun Tally.add(world: World) {
        weathers += world.weather
        for (foe in world.foes) {
            val sense = Senses.of(world)[foe]
            kinds += foe.kind
            if (sense.aware > sense.base) aware++
            if (sense.lastSeen != null) saw++
            if (sense.heard != null) heard++
        }
    }

    private fun requireSameMinds(staying: World, moving: World, what: String) {
        if (known(staying) == known(moving) && told(staying) == told(moving)) return
        val lines = staying.foes.mapNotNull { foe ->
            val one = describe(Senses.of(staying)[foe])
            val other = describe(Senses.of(moving)[foe])
            if (one == other) null else "${foe.kind} ${foe.id}: $one but $other"
        }
        throw AssertionError("Tick ${moving.tick}: the hidden soldier $what and enemies knew. $lines ${told(staying)} ${told(moving)}")
    }

    private fun describe(sense: Sense) = with(sense) { "aware $aware sees $seesNow last $lastSeen at $lastSeenTick heard $heard" }

    /** His own footsteps are the one difference that is allowed, because nobody is near enough to hear them. */
    private fun told(world: World) = world.events.filter { it !is Event.Step }

    private fun known(world: World) = Digest().also { world.parts.getValue("n021").digest(it) }.value

    fun showHim(): Boolean {
        if (hides.isEmpty()) return false
        val foe = world.watchers().firstOrNull() ?: return false
        val at = foe.pos + forward(foe.heading) * 5.0
        val shown = world.copy().put(Hide(at, Stance.STAND))
        if (at !in world.size || !canSee(shown, shown.foe(foe.id)!!, shown.soldier)) return false
        val hidden = world.copy().put(hides[0])
        repeat(3) {
            quiet.step(shown, Input())
            quiet.step(hidden, Input())
        }
        assertTrue(Senses.of(shown)[foe.id].seesNow, "A ${foe.kind} did not see him 5 m ahead")
        assertNotEquals(known(hidden), known(shown))
        return true
    }

    fun letThemHearHim(): Boolean {
        val foe = world.foes.firstOrNull { it.hp > 0.0 && !it.surrendered } ?: return false
        val away = forward(foe.heading + PI)
        val start = Hide(foe.pos + away * 2.5, Stance.STAND)
        if (!isHidden(world, start, still = false)) return false
        val running = world.copy().put(start)
        val began = running.tick
        val steps = mutableListOf<Vec2>()
        repeat(12) {
            quiet.step(running, Input(away.x, away.y))
            running.events.filterIsInstance<Event.Step>().mapTo(steps) { it.at }
            if (!isHidden(running, Hide(running.soldier.pos, Stance.STAND), still = false)) return false
        }
        if (steps.isEmpty()) return false
        val heard = assertNotNull(Senses.of(running)[foe.id].heard, "A ${foe.kind} did not hear him run right behind his back")
        assertTrue(heard.tick >= began, "A ${foe.kind} remembers only an older noise, $heard")
        assertTrue(steps.any { distance(it, heard.at) <= heard.blur + 1e-9 }, "He heard $heard but the steps were at $steps")
        return true
    }

    private companion object {
        const val SOLDIER = 1L
        const val FIRST_FOE = 2L
        const val FOES = 10
        const val STRANGER = 999L
    }
}
