package app.sherdil.firstnight.loss

import app.sherdil.ai.minds.Acted
import app.sherdil.ai.minds.Changed
import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.Tell
import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.FirstNight
import app.sherdil.firstnight.Night
import app.sherdil.firstnight.devices
import app.sherdil.firstnight.hutHealth
import app.sherdil.rules.Action
import app.sherdil.rules.COVER_REACH
import app.sherdil.rules.Calibre
import app.sherdil.rules.Cause
import app.sherdil.rules.Cover
import app.sherdil.rules.CoverHeight
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Guard
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.InputLog
import app.sherdil.rules.Options
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.applyHit
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.guard
import app.sherdil.rules.hostile
import app.sherdil.rules.keyedEvents
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.script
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
        for (seed in listOf(7L, 8L)) retriesAgree(seed)
    }

    private fun retriesAgree(seed: Long) {
        // One more man stands far away through the whole night, so somebody is alive in every step.
        val mission = FirstNight.mission.let { night ->
            night.copy(scenario = night.scenario.copy(foes = night.scenario.foes + ScenarioFoe(FAR_GUARD, FoeKind.PEHREDAR, FAR_AWAY)))
        }
        // A second after each boundary something bangs beside him, so he decides something whatever the luck of the night.
        var boundaryTick = 0L
        val rules = enemies.with(Stage.NOISE) {
            if (it.tick == boundaryTick + TICKS_PER_SECOND) it.events += Event.Noise(it.soldier.id, FAR_AWAY + Vec2(0.0, 5.0), radius = 20.0)
        }
        val attempt = Attempt(mission, rules, seed)
        val player = Player()
        for (goal in listOf("reach", "plant", "defend", "collect", "mark")) {
            while (Night.of(attempt.world).step?.id != "chowki7_$goal") {
                // Between two boundaries this is no fair fight: he is healed, and the men of the attack fall as soon as they come.
                val world = attempt.world
                world.soldier.hp = 100.0
                if (goal == "collect") {
                    for (man in world.foes.filter { it.hostile && it.id != FAR_GUARD }) applyHit(world, Hit(man.id, 1000.0, Cause.BULLET, world.soldier.pos, by = null))
                }
                attempt.step(player.work(world))
                assertTrue(attempt.world.status == Status.PLAYING && attempt.world.tick < 15_000, "Seed $seed never came to $goal")
            }
            boundaryTick = attempt.world.tick
            val boundary = attempt.world.facts()
            assertTrue(attempt.world.foes.single { it.id == FAR_GUARD }.hostile)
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
                // Only what was decided on the boundary's own tick is not told again.
                val decided = boundary.size - 2
                assertEquals(boundary.filterIndexed { index, _ -> index != decided }, attempt.world.facts().filterIndexed { index, _ -> index != decided }, "Retry ${retry + 1} in $goal")
                for ((tick, input) in inputs.withIndex()) {
                    attempt.step(input)
                    assertEquals(first[tick], attempt.world.facts(), "Retry ${retry + 1} in $goal, $tick ticks on")
                }
            }
            attempt.loseAndRetry()
        }
        assertEquals(15, attempt.run)
    }

    private fun Attempt.loseAndRetry() {
        if (world.status == Status.PLAYING) {
            spoil()
            if (world.status == Status.PLAYING) fall()
        }
        retry()
        assertEquals(Status.PLAYING, world.status)
    }

    /** What a player does once he is shot at. None of them is good at it. */
    private enum class Mistake { FREEZES, RELOADS, DUCKS, RUNS, WANDERS, HIDES, HUNTS, HOLDS }

    /** One lost night, with what the test itself saw of it. */
    private class Lost(val name: String, val world: World, val log: InputLog, val cover: List<Cover>, val openTicks: Int) {
        val fall get() = world.loss?.primary as LossCause.SoldierFell
    }

    /** Plays until he falls, only through his input. Null when he is still alive at the end. */
    private fun lose(mistake: Mistake, fromTheAttack: Boolean, level: Difficulty, seed: Long): Lost? {
        val attempt = FirstNight.attempt(seed, Options(level))
        val log = InputLog("chowki7", seed, options = attempt.world.options)
        val player = Player()
        val random = Random(seed)
        var shotAt = false
        var astray = Input()
        // He comes from another side in every night, or all of them would end alike.
        val detour = Vec2(random.nextDouble(20.0, 140.0), random.nextDouble(60.0, 200.0))
        var there = false
        var openTicks = 0
        while (attempt.world.tick < if (mistake == Mistake.HIDES) 9000 else 4500) {
            val world = attempt.world
            val attacked = Night.of(world).step?.id.let { it != "chowki7_reach" && it != "chowki7_plant" }
            val ready = attacked || !fromTheAttack
            if (mistake == Mistake.HIDES && attacked || ready && world.events.any { it is Event.Shot && it.target == world.soldier.id }) shotAt = true
            if (world.tick % 60 == 0L) astray = random.nextDouble(2 * PI).let { Input(mx = sin(it), my = -cos(it), holdFire = true) }
            val input = when {
                !ready -> player.work(world)
                !shotAt && !there -> player.walk(world, detour).also { there = it == Input() }
                !shotAt -> player.hunt(world)
                // Far from the hut, so nobody defends it.
                mistake == Mistake.HIDES -> player.walk(world, Vec2(150.0, 200.0))
                mistake == Mistake.HUNTS -> player.hunt(world)
                mistake == Mistake.HOLDS -> Input()
                mistake == Mistake.FREEZES -> Input(holdFire = true)
                mistake == Mistake.RELOADS -> Input(reload = world.tick % 20 == 0L, holdFire = world.tick % 100 > 10)
                mistake == Mistake.DUCKS -> duck(world)
                mistake == Mistake.RUNS -> player.walk(world, world.size.let { Vec2(it.w / 2, it.h / 2) }).copy(sprint = true)
                else -> astray
            }
            val cover = world.cover.toList()
            log.record(world, input)
            attempt.step(input)
            openTicks = if (cover.all { gap(it.shape, world.soldier.pos) > 4.0 }) openTicks + 1 else 0
            if (world.status == Status.LOST) return Lost("$mistake $fromTheAttack $level $seed", world, log, cover, openTicks)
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
        // Cover protects 60 degrees to either side of its front, so a shot from beside it has less than half its length along that front.
        val beside = soldier.shelter?.let { sin(it.heading) * (kill.from.x - kill.at.x) - cos(it.heading) * (kill.from.y - kill.at.y) < metres / 2 - 1e-9 } == true
        return when {
            !stopped && ducked && beside -> Reason.EXPOSED_SIDE
            !stopped && open && soldier.action is Action.Reload -> Reason.RELOADING_IN_THE_OPEN
            !stopped && open && openTicks > 3 * TICKS_PER_SECOND -> Reason.OPEN_GROUND
            else -> null
        }
    }

    /** The night itself is recorded too. Played again it ends in the same loss. */
    private fun assertPlaysAgain(lost: Lost) {
        val again = FirstNight.mission.replay(lost.log, enemies)
        assertEquals(lost.world.loss, again.loss, lost.name)
        assertEquals(lost.world.fingerprint(), again.fingerprint(), lost.name)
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

    /** Every defeat of every pilot, one seed after the other, so the sample is not chosen by hand. */
    private fun defeats() = sequence {
        for (seed in 1L..MOST_SEEDS) for (mistake in Mistake.entries) for (level in listOf(Difficulty.JAWAN, Difficulty.COMMANDO, Difficulty.SHERDIL)) {
            // A man who hides does it when the attack begins.
            for (late in if (mistake == Mistake.HIDES) listOf(true) else listOf(false, true)) lose(mistake, late, level, seed)?.let { yield(it) }
        }
    }

    @Test
    fun `Loss enemy · in a sample of real defeats every cause is a recorded event and every bearing fits the last view`() {
        val sample = defeats().take(100).toList()
        assertEquals(100, sample.size, "Too few defeats to check in $MOST_SEEDS seeds")
        for (lost in sample) {
            val world = lost.world
            assertEquals(world.keyedEvents().first().key.tick, world.loss?.tick, lost.name)
            val post = world.loss?.primary as? LossCause.PostFell
            if (post != null) {
                // The hut burned on this tick, with an armed man close to it and the soldier alive.
                assertEquals(listOf(post.post), world.events.filterIsInstance<PostLost>().map { it.post }, lost.name)
                assertEquals(0.0, Night.of(world).hutHealth, lost.name)
                val walls = Night.of(world).defend.hut.walls
                assertTrue(world.soldier.hp > 0 && world.foes.any { it.hp > 0 && !it.surrendered && gap(walls, it.pos) <= 4.0 }, lost.name)
                assertPlaysAgain(lost)
                continue
            }
            val kill = world.events.filterIsInstance<Event.Kill>().single { it.target == world.soldier.id }
            val fall = assertNotNull(world.loss?.causes?.single() as? LossCause.SoldierFell, lost.name)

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

            assertPlaysAgain(lost)
        }
        // The evidence quotes these lines.
        val (posts, falls) = sample.partition { it.world.loss?.primary is LossCause.PostFell }
        val reasons = falls.groupingBy { it.fall.reason }.eachCount()
        println("HIDDEN SHOOTER ${falls.count { it.fall.hit?.seen == false }}")
        println("SAMPLE ${sample.size} defeats: the hut ${posts.size}, $reasons")
        println("WITHOUT ADVICE ${falls.filter { it.fall.reason == null }.groupingBy { it.unadvised() }.eachCount()}")
    }
}

/** Long enough to cross the whole map. */
private const val MOST_TICKS = 60 * TICKS_PER_SECOND
private const val MORE_TICKS = 5 * TICKS_PER_SECOND

private const val FAR_GUARD = 401L
private val FAR_AWAY = Vec2(150.0, 210.0)

/** A search ends here. Each seed is 45 nights. */
private const val MOST_SEEDS = 60L
