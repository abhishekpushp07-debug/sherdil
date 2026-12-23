package app.sherdil.firstnight.loss

import app.sherdil.ai.minds.Acted
import app.sherdil.ai.minds.Changed
import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.Tell
import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.Night
import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.devices
import app.sherdil.rules.Action
import app.sherdil.rules.COVER_REACH
import app.sherdil.rules.Calibre
import app.sherdil.rules.Cause
import app.sherdil.rules.Cover
import app.sherdil.rules.CoverHeight
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Event
import app.sherdil.rules.Guard
import app.sherdil.rules.Input
import app.sherdil.rules.InputLog
import app.sherdil.rules.Options
import app.sherdil.rules.Shape
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.guard
import app.sherdil.rules.insideArc
import app.sherdil.rules.keyedEvents
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The night with foes who see, hear and shoot for themselves. */
class LossEnemyTest {
    /** One tick as the player and the men are in it, so a difference says what is wrong and not only that something is. */
    private fun World.facts() = listOf(
        "tick $tick in ${Night.of(this).step?.id}",
        "men ${foes.map { listOf(it.id, it.pos, it.heading, it.hp, it.posture, it.stance) }}",
        "minds ${foes.map { it.id to Minds.of(this)[it].state }}",
        "soldier ${soldier.pos} ${soldier.hp} ${soldier.gun?.rounds} ${Calibre.entries.map { soldier.ammo[it] }}",
        "bag ${soldier.bag.map { it.itemId to it.count }}, ${soldier.devices} devices",
        "ground ${items.map { listOf(it.id, it.itemId, it.count, it.pos) }}",
        "decided ${decisions()}",
        "print ${fingerprint()}",
    )

    /** A man changed his mind, or began or finished something. */
    private fun World.decisions() = events.filter { it is Changed || it is Tell || it is Acted }

    @Test
    fun `Loss enemy · from each of the five steps two retries go on exactly as the night did before the loss`() {
        for (seed in listOf(7L, 1999L)) {
            val attempt = Attempt(chowki7(), enemies, seed)
            val player = Player()
            for (goal in listOf("reach", "plant", "defend", "collect", "mark")) {
                while (Night.of(attempt.world).step?.id != "chowki7_$goal") {
                    attempt.step(player.work(attempt.world))
                    assertEquals(Status.PLAYING, attempt.world.status, "Seed $seed on the way to $goal")
                }
                val boundary = attempt.world.facts()
                // He goes for the nearest man until somebody decides something, and five seconds longer.
                val hunter = Player()
                val inputs = mutableListOf<Input>()
                val first = mutableListOf<List<String>>()
                var left = MOST_TICKS
                while (left-- > 0 && attempt.world.status == Status.PLAYING) {
                    inputs += hunter.hunt(attempt.world)
                    attempt.step(inputs.last())
                    first += attempt.world.facts()
                    if (left > MORE_TICKS && attempt.world.decisions().isNotEmpty()) left = MORE_TICKS
                }
                assertTrue(first.any { "decided []" !in it }, "Nobody decided anything after $goal")

                repeat(2) { retry ->
                    attempt.loseAndRetry()
                    assertEquals(boundary.dropLast(2), attempt.world.facts().dropLast(2), "Retry ${retry + 1} in $goal")
                    assertEquals(boundary.last(), attempt.world.facts().last())
                    for ((tick, input) in inputs.withIndex()) {
                        attempt.step(input)
                        assertEquals(first[tick], attempt.world.facts(), "Retry ${retry + 1} in $goal, $tick ticks on")
                    }
                }
                attempt.loseAndRetry()
            }
            assertEquals(15, attempt.run)
        }
    }

    private fun Attempt.loseAndRetry() {
        if (world.status == Status.PLAYING) {
            spoil()
            if (world.status == Status.PLAYING) fall()
        }
        retry()
        assertEquals(Status.PLAYING, world.status)
    }

    /** What a careless player does once he is shot at. */
    private enum class Mistake { FREEZES, RELOADS, DUCKS, RUNS, WANDERS }

    /** Where everyone was at the end of a tick, and who shot at him in it. */
    private class Tick(world: World) {
        val at = world.soldier.pos
        val open = world.soldier.guard == Guard.OPEN
        val armed = world.foes.filter { it.hp > 0 && !it.surrendered }.map { it.id to it.pos }
        val shooters = world.events.filter { it is Event.Shot && it.target == 0L }.map { (it as Event.Shot).who }
        val seen = shooters.any { it in world.visible }
    }

    /** One lost night, with what the test itself saw of it. */
    private class Lost(val name: String, val world: World, val log: InputLog, val cover: List<Cover>, val openTicks: Int, val ticks: List<Tick>) {
        val fall get() = world.loss?.primary as LossCause.SoldierFell
    }

    /** Plays until he falls, only through his input. Null when he is still alive at the end. */
    private fun lose(mistake: Mistake, fromTheAttack: Boolean, level: Difficulty, seed: Long): Lost? {
        val attempt = Attempt(chowki7(), enemies, seed, Options(level))
        val log = InputLog("chowki7", seed, options = attempt.world.options)
        val player = Player()
        val random = Random(seed)
        var shotAt = false
        var astray = Input()
        // He comes from another side in every night, or all of them would end alike.
        val detour = Vec2(random.nextDouble(20.0, 140.0), random.nextDouble(60.0, 200.0))
        var there = false
        var openTicks = 0
        val ticks = mutableListOf<Tick>()
        while (attempt.world.tick < 4500) {
            val world = attempt.world
            val attacked = Night.of(world).step?.id.let { it != "chowki7_reach" && it != "chowki7_plant" }
            val ready = attacked || !fromTheAttack
            if (ready && world.events.any { it is Event.Shot && it.target == world.soldier.id }) shotAt = true
            if (world.tick % 60 == 0L) astray = random.nextDouble(2 * PI).let { Input(mx = sin(it), my = -cos(it), holdFire = true) }
            val input = when {
                !ready -> player.work(world)
                !shotAt && !there -> player.walk(world, detour).also { there = it == Input() }
                !shotAt -> player.hunt(world)
                mistake == Mistake.FREEZES -> Input(holdFire = true)
                mistake == Mistake.RELOADS -> Input(reload = world.tick % 20 == 0L, holdFire = world.tick % 100 > 10)
                mistake == Mistake.DUCKS -> duck(world)
                mistake == Mistake.RUNS -> player.walk(world, world.size.let { Vec2(it.w / 2, it.h / 2) }).copy(sprint = true)
                else -> astray
            }
            val cover = world.cover.toList()
            log.record(world, input)
            attempt.step(input)
            ticks += Tick(world)
            openTicks = if (cover.all { gap(it.shape, world.soldier.pos) > 4.0 }) openTicks + 1 else 0
            if (world.status == Status.LOST) return Lost("$mistake $fromTheAttack $level $seed", world, log, cover, openTicks, ticks)
        }
        return null
    }

    private fun duck(world: World): Input {
        val at = world.soldier.pos
        val low = world.cover.filter { it.kind.height == CoverHeight.LOW }.minBy { gap(it.shape, at) }.shape
        if (gap(low, at) < 0.6) return Input(aad = true, holdFire = true)
        val way = nearest(low, at) - at
        return (way * (1 / way.length)).let { Input(mx = it.x, my = it.y, holdFire = true) }
    }

    // The test measures for itself, so a mistake in the loss record cannot hide in both.
    private fun nearest(shape: Shape, at: Vec2) = when (shape) {
        is Shape.Box -> Vec2(at.x.coerceIn(shape.x, shape.x + shape.w), at.y.coerceIn(shape.y, shape.y + shape.h))
        is Shape.Circle -> Vec2(shape.x, shape.y)
    }

    private fun gap(shape: Shape, at: Vec2) = distance(nearest(shape, at), at) - if (shape is Shape.Circle) shape.r else 0.0

    /** The reason as the rules of N044.06 to .11 give it, from the event and what the test saw. */
    private fun Lost.reason(kill: Event.Kill): Reason? {
        if (kill.cause == Cause.BLAST) return Reason.BLAST
        if (kill.cause != Cause.BULLET) return null
        val shot = world.events.indexOfFirst { it is Event.Shot && it.who == kill.who && it.target == 0L }
        val broken = world.events.take(max(shot, 0)).filterIsInstance<Event.CoverBroken>().map { it.id }
        val standing = cover.filter { it.id !in broken }
        val metres = distance(kill.at, kill.from)
        val stopped = (0..(metres * 100).toInt()).any { step ->
            val at = kill.at + (kill.from - kill.at) * (step / (metres * 100))
            standing.any { gap(it.shape, at) <= 0.0 && (step <= 150 || it.kind.height != CoverHeight.LOW) }
        }
        val soldier = world.soldier
        val open = standing.all { gap(it.shape, kill.at) > 4.0 }
        val ducked = soldier.guard == Guard.DUCKED && standing.any { it.id == soldier.shelter?.cover && gap(it.shape, kill.at) <= COVER_REACH }
        return when {
            stopped -> null
            ducked && !insideArc(world, soldier, kill.from) -> Reason.EXPOSED_SIDE
            open && soldier.action is Action.Reload -> Reason.RELOADING_IN_THE_OPEN
            open && openTicks > 3 * TICKS_PER_SECOND -> Reason.OPEN_GROUND
            tooClose(kill) -> Reason.WENT_TOO_CLOSE
            stood(kill) -> Reason.STOOD_UNDER_FIRE
            else -> null
        }
    }

    private fun Lost.tooClose(kill: Event.Kill): Boolean {
        val before = ticks.getOrNull(ticks.size - 91) ?: return false
        val man = before.armed.find { it.first == kill.who }?.second ?: return false
        val his = distance(before.at, man) - distance(kill.at, man)
        val theirs = distance(before.at, man) - distance(before.at, kill.from)
        return kill.who in world.visible && distance(kill.from, kill.at) <= 5 && before.armed.all { distance(it.second, before.at) > 10 } && his > theirs
    }

    private fun Lost.stood(kill: Event.Kill): Boolean {
        val last = ticks.takeLast(91)
        // Backwards from the end, for as long as no three seconds go by without a round.
        val rounds = ticks.indices.filter { ticks[it].shooters.isNotEmpty() }.reversed()
        val first = rounds.zipWithNext().takeWhile { (late, early) -> late - early <= 90 }.lastOrNull()?.second ?: return false
        return ticks.lastIndex - first >= 90 && last.any { it.seen } && last.all { it.open && distance(it.at, kill.at) <= 1 }
    }

    /** What a player who gets no advice had around him. */
    private fun Lost.unadvised() = listOf(
        if (fall.hit?.seen == true) "shooter seen" else "shooter hidden",
        "${world.soldier.guard}",
        when (cover.minOf { gap(it.shape, fall.at) }) {
            in 0.0..COVER_REACH -> "cover in reach"
            in 0.0..4.0 -> "cover within 4 m"
            else -> "$openTicks ticks in the open"
        },
    )

    @Test
    fun `Loss enemy · in a sample of real defeats every cause is a recorded event and every bearing fits the last view`() {
        val sample = Mistake.entries.flatMap { mistake ->
            listOf(false, true).flatMap { late ->
                listOf(Difficulty.JAWAN, Difficulty.COMMANDO, Difficulty.SHERDIL).flatMap { level ->
                    (1L..6L).mapNotNull { lose(mistake, late, level, seed = it) }
                }
            }
        }
        for (lost in sample) {
            val world = lost.world
            val kill = world.events.filterIsInstance<Event.Kill>().single { it.target == world.soldier.id }
            val fall = assertNotNull(world.loss?.causes?.single() as? LossCause.SoldierFell, lost.name)
            assertEquals(world.keyedEvents().first().key.tick, world.loss?.tick, lost.name)

            // Somebody who is really there fired this round on this tick, and it hit.
            val killer = assertNotNull(world.foes.find { it.id == kill.who }, lost.name)
            if (kill.cause == Cause.BULLET) assertTrue(world.events.any { it is Event.Shot && it.who == killer.id && it.from == kill.from && it.weapon == kill.weapon }, lost.name)
            assertTrue(world.events.any { it is Event.Hit && it.who == killer.id && it.target == 0L && it.from == kill.from && it.at == kill.at }, lost.name)
            val metres = hypot(kill.from.x - kill.at.x, kill.from.y - kill.at.y)
            assertEquals(kill.at, fall.at, lost.name)
            val hit = FatalHit(killer.id, killer.kind, kill.weapon, kill.cause, kill.from, metres, seen = killer.id in world.visible)
            assertEquals(hit, fall.hit?.copy(distance = metres), lost.name)
            assertEquals(metres, assertNotNull(fall.hit).distance, 1e-9, lost.name)
            assertEquals(lost.reason(kill), fall.reason, lost.name)

            // Along the camera and to its right, as the picture is drawn.
            for (view in listOf(world.soldier.heading, 0.0, 2.0, -3.0)) {
                val report = assertNotNull(world.lossReport(view))
                val away = kill.from - kill.at
                val ahead = away.x * sin(view) - away.y * cos(view)
                val right = away.x * cos(view) + away.y * sin(view)
                val shooter = report.shooter
                if (!hit.seen || kill.cause == Cause.BLAST) assertNull(shooter?.bearing, lost.name)
                else {
                    val off = assertNotNull(shooter?.bearing, lost.name) - atan2(right, ahead)
                    assertTrue(abs(atan2(sin(off), cos(off))) < 1e-9, "${lost.name} seen from $view is $off off")
                }
            }

            // The night itself is recorded too. Played again it ends in the same loss.
            val again = chowki7().replay(lost.log, enemies)
            assertEquals(world.loss, again.loss, lost.name)
            assertEquals(world.fingerprint(), again.fingerprint(), lost.name)
        }
        // The evidence quotes these two lines.
        val reasons = sample.groupingBy { it.fall.reason }.eachCount()
        println("SAMPLE ${sample.size} defeats: $reasons")
        println("WITHOUT ADVICE ${sample.filter { it.fall.reason == null }.groupingBy { it.unadvised() }.eachCount()}")
        assertTrue(sample.size >= 60 && reasons.size >= 3, "$reasons")
    }
}

/** Long enough to cross the whole map. */
private const val MOST_TICKS = 60 * TICKS_PER_SECOND
private const val MORE_TICKS = 5 * TICKS_PER_SECOND
