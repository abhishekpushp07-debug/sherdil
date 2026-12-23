package app.sherdil.game.campaign

import app.sherdil.game.words.Words
import kotlin.math.abs
import kotlin.math.hypot

/** A compact, standalone route through Baaz Ki Nazar for the campaign bridge. */
internal class Baaz : Chapter {
    data class Report(
        val serial: Int,
        val sourceEast: Double,
        val sourceNorth: Double,
        val listenerEast: Double,
        val listenerNorth: Double,
        val damage: Int,
    )

    private data class Point(val x: Double, val y: Double) {
        fun distance(x: Double, y: Double) = hypot(this.x - x, this.y - y)
        fun draw(out: SceneSink, feature: Feature, scale: Double = 1.0) = out.put(feature, x, y, scale)
    }

    private val rock = Point(0.0, 38.0)
    private val cache = Point(-8.0, 45.0)
    private val secondHide = Point(13.0, 44.0)
    private val posts = listOf(Point(-9.0, 51.0), Point(0.0, 53.0), Point(9.0, 51.0))
    private val nests = listOf(Point(-12.0, 161.0), Point(0.0, 167.0), Point(12.0, 162.0))
    private val exit = Point(0.0, 179.0)
    private val stones = listOf(
        Point(0.0, 0.0), Point(-8.0, 10.0), Point(7.0, 19.0), Point(-7.0, 28.0), rock, cache, secondHide,
        Point(-12.0, 64.0), Point(12.0, 64.0), Point(-12.0, 79.0), Point(12.0, 79.0),
        Point(-11.0, 96.0), Point(11.0, 96.0), Point(-12.0, 113.0), Point(12.0, 113.0),
        Point(-10.0, 131.0), Point(10.0, 131.0), Point(-11.0, 148.0), Point(11.0, 148.0),
    )

    override var step = 0
        private set
    override var x = 0.0
        private set
    override var y = 0.0
        private set
    override var hp = 100
        private set
    override var result = Result.LIVE
        private set

    private var marked = 0
    private var scanTicks = 0
    private var activeNest = 0
    private var decoyNest: Int? = null
    private var decoyTicks = 0
    private var nestShots = 0
    var bossHp = 260
        private set
    private var shotIn = 83
    private var boltTicks = 0
    private var cooldown = 0
    private var ammo = 12
    override val roundsFired get() = 12 - ammo
    val aimEast get() = nests[activeNest].x
    val aimNorth get() = nests[activeNest].y
    var lastReport: Report? = null
        private set
    private var smokes = 2
    private var smokeAt: Point? = null
    private var smokeTicks = 0
    private var crouched = false
    private var smokeHeld = false
    private var hasLogbook = false
    private var foundHide = false
    private var hitByBaaz = false
    private var longFinish = false
    private var line = BaazRadio.RIDGE
    private var lineTicks = 108
    val radio: Words?
        get() = line.takeIf { result == Result.LIVE && lineTicks > 0 && boltTicks == 0 && risk == 0f }
    private fun transmit(message: Words, duration: Int = 108) {
        line = message
        lineTicks = duration
    }
    private var notice = "Watch for the scope glint."
    private var noticeTicks = 55
    var bridgeTick = -1
        private set
    val lampHit get() = bridgeTick == LAMP_TICK
    val ropeHit get() = bridgeTick == ROPE_TICK
    val bridgeDown get() = bridgeTick >= ROPE_TICK
    val crossingInView get() = bridgeTick in 0..79
    val footing: Double get() {
        if (bridgeDown || abs(x) > BRIDGE_HALF_WIDTH) return .0
        val approach = minOf(y - BRIDGE_SOUTH_BANK, BRIDGE_NORTH_BANK - y)
        return .27 * (1.0 + approach / .78).coerceIn(.0, 1.0)
    }
    private val onDeck get() = abs(x) <= BRIDGE_HALF_WIDTH && y in BRIDGE_SOUTH_BANK..BRIDGE_NORTH_BANK
    private val underSmoke get() = smokeAt?.distance(x, y)?.let { it < 10.0 } == true
    private val sheltered get() = underSmoke || stones.any { it.distance(x, y) < 3.8 } ||
        crouched && posts.any { it.distance(x, y) < 3.2 } ||
        crouched && y > 148.0 && abs(x) > 10.0

    private val goal: Point get() = when (step) {
        0 -> rock
        1 -> cache
        2 -> posts[marked.coerceAtMost(posts.lastIndex)]
        3 -> if (y < 65.0) posts[activeNest] else nests[activeNest]
        else -> if (hasLogbook) exit else nests[activeNest]
    }
    override val goalX get() = goal.x
    override val goalY get() = goal.y
    override val objective get() = when (step) {
        0 -> "Reach the observation rock"
        1 -> "Take the Nishanchi and doorbeen"
        2 -> "Mark Baaz's nests ($marked/3)"
        3 -> if (crossingInView) "Stay clear of the crossing" else "Down for glint. Fire after the shot."
        else -> if (hasLogbook) "Take the ridge path out" else "Recover the logbook at the nest"
    }
    override val action get() = when {
        crouched && smokes > 0 && smokeTicks == 0 && step < 4 -> "Smoke"
        step == 1 || step == 4 && !hasLogbook -> "Collect"
        step == 2 -> "Scan"
        step == 3 -> "Fire"
        else -> ""
    }
    override val status get() = when (step) {
        2 -> "Nests $marked/3 · Smoke $smokes"
        3 -> "Baaz $bossHp · DMR $ammo · Smoke $smokes"
        4 -> if (hasLogbook) "Logbook secured" else "Baaz defeated"
        else -> "Smoke $smokes"
    }
    override val risk get() = if (result == Result.LIVE && step < 4 && !sheltered && shotIn <= WARNING) {
        (WARNING - shotIn + 1).toFloat() / WARNING
    } else 0f
    override val cue get() = when {
        result == Result.WON -> "The logbook lists our patrol times. The last pages are in another hand."
        result == Result.LOST -> "You fell. Move when the shot passes, then get low at the next rock."
        risk > .0f -> "Scope glint. Get to cover."
        noticeTicks > 0 -> notice
        else -> ""
    }
    override val stars get() = (if (!hitByBaaz && result == Result.WON) 1 else 0) +
        (if (longFinish) 1 else 0) + (if (foundHide) 1 else 0)

    override fun tick(input: Orders) {
        if (result != Result.LIVE) return
        if (lineTicks > 0) lineTicks--
        crouched = input.low
        if (bridgeTick >= 0) {
            bridgeTick++
            if (lampHit) {
                transmit(BaazRadio.DARK)
                say("Lamp shot out. Stay off the bridge!")
            }
            if (ropeHit) {
                transmit(BaazRadio.BANKS, 47)
                say("Rope cut. Go around the banks.")
            }
        }
        move(input)
        if (noticeTicks > 0) noticeTicks--
        if (cooldown > 0) cooldown--
        if (smokeTicks > 0 && --smokeTicks == 0) smokeAt = null
        if (decoyTicks > 0 && --decoyTicks == 0) decoyNest = null

        // A held smoke press owns its finger until release. A fresh crouched press with
        // an empty pouch or an existing cloud must perform the displayed interaction.
        val smokeOrder = crouched && input.act && step < 4 &&
            (smokeHeld || (smokes > 0 && smokeTicks == 0))
        if (smokeOrder && !smokeHeld) {
            smokes--
            smokeAt = Point(x, y)
            smokeTicks = 125
            if (!crossingInView) transmit(BaazRadio.SMOKE)
            say("Smoke is up. Move to the next rock.")
        }
        smokeHeld = smokeOrder
        advanceScope()
        if (result != Result.LIVE) return

        val act = input.act && !smokeOrder
        if (!foundHide && step in 1..3 && secondHide.distance(x, y) <= 2.8) {
            foundHide = true
            if (!crossingInView) transmit(BaazRadio.SECOND)
            say("Second hide found.")
        }
        when (step) {
            0 -> if (goal.distance(x, y) <= 3.0) go(1, "The spotter's hide is above the rock.")
            1 -> if (act && goal.distance(x, y) <= 2.8) go(2, "Use the doorbeen at each spotting post.")
            2 -> scan(input, act)
            3 -> if (act && cooldown == 0) fire(input)
            4 -> {
                if (!hasLogbook && act && goal.distance(x, y) <= 3.0) {
                    hasLogbook = true
                    transmit(BaazRadio.EXIT)
                    say("Logbook secured. Take the path out.")
                }
                if (hasLogbook && exit.distance(x, y) <= 3.0) result = Result.WON
            }
        }
    }

    private fun move(input: Orders) {
        if (!input.east.isFinite() || !input.north.isFinite()) return
        val scale = (if (crouched) 4.2 else 8.4) / (30.0 * hypot(input.east, input.north).coerceAtLeast(1.0))
        val nextX = (x + input.east * scale).coerceIn(-17.0, 17.0)
        val nextY = (y + input.north * scale).coerceIn(0.0, exit.y)
        // A runner already on the planks when the rope parts scrambles to the
        // nearer bank during the swing instead of getting trapped over the void.
        if (bridgeDown && onDeck) {
            y = if (y <= ROPE_NORTH) y - .28 else y + .28
            return
        }
        if (!gap(nextX, y)) x = nextX
        if (!gap(x, nextY)) y = nextY
    }

    private fun gap(x: Double, y: Double) =
        abs(x) < 5.0 && y in BRIDGE_SOUTH_BANK..BRIDGE_NORTH_BANK && (bridgeDown || abs(x) > BRIDGE_HALF_WIDTH)

    private fun advanceScope() {
        if (step == 4) return
        if (boltTicks > 0 && --boltTicks == 0 && nestShots >= 2) {
            decoyNest = activeNest
            decoyTicks = 66
            activeNest = (activeNest + 1) % nests.size
            nestShots = 0
            if (step == 3) {
                transmit(BaazRadio.DECOY, 42)
                say("Baaz moved. The old glint is a decoy.")
            }
        }
        if (--shotIn > 0) return
        val wounded = step == 3 && bossHp <= 90
        shotIn = if (wounded) 63 else if (step == 3) 86 else 103
        boltTicks = if (wounded) 27 else 35
        nestShots++
        val before = hp
        if (!sheltered) {
            hp = (hp - if (wounded) 32 else 29).coerceAtLeast(0)
            hitByBaaz = true
            if (hp == 0) result = Result.LOST
        }
        lastReport = Report(
            serial = (lastReport?.serial ?: 0) + 1,
            sourceEast = aimEast,
            sourceNorth = aimNorth,
            listenerEast = x,
            listenerNorth = y,
            damage = before - hp,
        )
        say(if (step == 3) "Baaz fired. Bolt open." else "The shot passed. Move now.")
    }

    private fun scan(input: Orders, act: Boolean) {
        val close = goal.distance(x, y) <= 3.2
        val aimed = goal.distance(x, y) <= 12.0 && tapped(input, goal)
        scanTicks = if (act && (close || aimed)) scanTicks + 1 else 0
        if (scanTicks < 18) return
        scanTicks = 0
        marked++
        if (marked == nests.size) {
            bridgeTick = 0
            // Give both structural shots their own beats before the next scope tell.
            shotIn = 109
            boltTicks = 0
            nestShots = 0
            activeNest = 0
            decoyNest = null
            decoyTicks = 0
            go(3, "All three marked. Watch the lamp.")
        } else say("Nest marked. Move to the next post.")
    }

    private fun fire(input: Orders) {
        val nest = nests[activeNest]
        val post = posts[activeNest]
        val range = nest.distance(x, y)
        val close = range <= 12.0
        val hasLine = close || post.distance(x, y) <= 3.2 ||
            post.distance(x, y) <= 11.0 && tapped(input, post)
        if (ammo == 0 || underSmoke || !hasLine || (!close && boltTicks == 0)) return
        if (!close && decoyNest?.let { tapped(input, posts[it]) } == true && !tapped(input, post)) {
            say("False glint. Find the live post.")
            return
        }
        ammo--
        cooldown = if (close) 26 else 38
        bossHp = (bossHp - if (close) 96 else 68).coerceAtLeast(0)
        when {
            bossHp == 0 -> {
                longFinish = range > 100.0
                go(4, "Baaz is down. Take the ridge to his nest.")
            }
            bossHp <= 90 -> say("Baaz is wounded. His shots come faster.")
            else -> say("Hit. Get low before the next glint.")
        }
    }

    private fun tapped(input: Orders, point: Point): Boolean {
        val tx = input.aimX ?: return false
        val ty = input.aimY ?: return false
        return point.distance(tx, ty) < 2.8
    }

    private fun go(next: Int, line: String) {
        step = next
        transmit(BaazRadio.STEPS[next])
        say(line)
    }

    private fun say(line: String) {
        notice = line
        noticeTicks = 62
    }

    override fun scene(out: SceneSink) {
        for (stone in stones) stone.draw(out, Feature.ROCK, 1.3)
        for ((index, post) in posts.withIndex()) {
            post.draw(out, if (index < marked) Feature.SAFE else Feature.TRACK, 2.5)
        }
        if (step < 2) cache.draw(out, Feature.CACHE)
        if (!foundHide) secondHide.draw(out, Feature.CACHE, .7)
        if (!bridgeDown) {
            out.put(Feature.BRIDGE, .0, ROPE_NORTH, 1.0)
            if (bridgeTick < LAMP_TICK) out.put(Feature.SIGNAL, LAMP_EAST, LAMP_NORTH, .8)
        } else out.put(Feature.DANGER, .0, ROPE_NORTH, 4.0)
        for (nest in nests) nest.draw(out, Feature.NEST)
        if (step < 4) {
            nests[activeNest].draw(out, Feature.SNIPER)
            if (lampHit || ropeHit) nests[activeNest].draw(out, Feature.GLINT)
            if (shotIn <= WARNING || boltTicks > 0) {
                posts[activeNest].draw(out, Feature.GLINT)
                nests[activeNest].draw(out, Feature.GLINT)
            }
            decoyNest?.let { posts[it].draw(out, Feature.GLINT, .65) }
        }
        if (step == 4 && !hasLogbook) nests[activeNest].draw(out, Feature.LOOT)
        smokeAt?.draw(out, Feature.SAFE, 10.0)
    }

    private companion object {
        const val WARNING = 23
    }
}
