package app.sherdil.actors.hold

import app.sherdil.actors.hold.tools.AHEAD
import app.sherdil.actors.hold.tools.stand
import app.sherdil.actors.rig.Vec3
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Slot
import app.sherdil.rules.Stage
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.scenarios.range
import app.sherdil.rules.shootAt
import kotlin.test.assertTrue

/** The range with one foe 15 metres ahead who outlasts any test. */
fun duel(options: Options = Options()): World {
    val scenario = range()
    return scenario.copy(foes = scenario.foes.take(1)).world(seed = 7, options).also { it.foes[0].hp = 1e6 }
}

/** The range with nobody on it. */
fun alone() = range().copy(foes = emptyList()).world(seed = 7)

fun World.arm(weapon: Weapon, rounds: Int = weapon.magazine) {
    soldier.hand = Slot.entries.first { it.fits(weapon) }
    soldier[soldier.hand] = newGun(weapon, rounds)
    soldier.ammo.add(requireNotNull(weapon.calibre), weapon.magazine)
}

/** Steps the real rules until something holds, and answers with the number of ticks that took. */
fun World.stepUntil(input: Input = Input(), rules: Rules = Rules.BASE, most: Int = 400, done: World.() -> Boolean): Int {
    repeat(most) {
        rules.step(this, input)
        if (done()) return it + 1
    }
    error("Still waiting after $most ticks")
}

/** The real rules, with one certain hit on the soldier during the given tick. */
fun hitOnTick(tick: Long) = Rules.BASE.with(Stage.AI) {
    if (it.tick == tick) shootAt(it, it.foes[0], Weapon.PISTOL, it.soldier, chance = 1.0)
}

/** The pouch on his chest, seen from a gun that he has brought down to load. */
fun pouchFrom(weapon: Weapon) = hold(weapon, stand(), 0.0, 0.0, AHEAD, dip = 1.0).pouch
val POUCH = pouchFrom(Weapon.INSAS)

/**
 * The farthest a palm may go in one tick: 12 cm, or 3.6 metres a second. A quick reach for something near peaks at two
 * to four metres a second, and only a punch is much faster.
 */
const val PALM_LIMIT = 0.12

/** Both hands and every part after each tick of the real rules. The first tick has the number 1. */
class Film(
    val world: World, ticks: Int, rules: Rules = Rules.BASE, pouch: Vec3 = POUCH, before: (World) -> Unit = {}, input: (Int) -> Input,
) {
    private val recent = Recent(world.soldier.id)
    private val start = run {
        // The tick before the film shows him at rest.
        Rules.BASE.step(world, Input(holdFire = true))
        recent.observe(world)
        before(world)
        requireNotNull(recent.hands(pouch))
    }
    /** Five moments of each tick. The last one is the tick itself. */
    private val moments = List(ticks) {
        rules.step(world, input(it + 1))
        recent.observe(world)
        listOf(0.25, 0.5, 0.75, 0.999, 1.0).map { fraction -> requireNotNull(recent.hands(pouch, fraction)) }
    }

    operator fun get(tick: Int) = if (tick == 0) start else moments[tick - 1].last()

    fun during(tick: Int) = moments[tick - 1]
    val ticks = 1..ticks

    /** The farthest either palm goes in one tick, and that tick. A new gun in his hands starts a new measure. */
    fun fastest(during: IntRange = ticks) = during
        .map { maxOf(gap(this[it].left.at, this[it - 1].left.at), gap(this[it].right, this[it - 1].right)) to it }.maxBy { it.first }
}

fun gap(a: Vec3, b: Vec3) = (a - b).length

/**
 * Within its own depth a box has to lie on the line it slides along. A magazine well leaves it about 3 mm of play. Past
 * its own width it is beside the gun and free to go anywhere.
 */
fun Film.checkBoxPath(weapon: Weapon, depth: Double, during: IntRange, said: String) {
    val well = SOCKETS.getValue(weapon).feed!!
    val out = if (weapon == Weapon.SMG) -Vec3.RIGHT else -Vec3.UP
    for (tick in during) for (frame in during(tick)) {
        val from = frame.box!!.at - well
        val aside = (from - out * (from dot out)).length
        assertTrue((from dot out) > depth - 0.003 || aside < 0.003 || aside > 0.045, "$said: $aside m aside and ${from dot out} m out on tick $tick")
    }
}

/** A box that has left the well sits in the left palm in the same way at every moment. */
fun Film.checkBoxInHand(weapon: Weapon, during: IntRange, said: String) {
    val well = SOCKETS.getValue(weapon).feed!!
    var grab: Vec3? = null
    for (tick in during) for (frame in during(tick)) {
        val box = frame.box!!.at
        if (gap(box, well) < 1e-9) continue
        // Seen from the box, so that a turning box takes the hand with it.
        val held = frame.box!!.place.inverse() * frame.left.at
        val first = grab ?: held.also { grab = it }
        assertTrue(gap(held, first) < 1e-9, "$said: the box is ${gap(held, first)} m out of his hand on tick $tick")
    }
}
