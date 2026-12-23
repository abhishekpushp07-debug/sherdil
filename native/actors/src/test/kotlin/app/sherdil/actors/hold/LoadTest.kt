package app.sherdil.actors.hold

import app.sherdil.actors.hold.tools.AHEAD
import app.sherdil.actors.hold.tools.Misses
import app.sherdil.actors.hold.tools.facesOf
import app.sherdil.actors.hold.tools.gloveOf
import app.sherdil.actors.hold.tools.skinOf
import app.sherdil.actors.hold.tools.stand
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Socket
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.solve
import app.sherdil.rules.Feed
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Stance
import app.sherdil.rules.Weapon
import app.sherdil.rules.reloadTicks
import kotlin.math.abs
import kotlin.math.asin
import kotlin.test.Test
import kotlin.test.assertTrue

/** The reload of a box on the whole solved man, through the real rules. */
class LoadTest {
    private val worked = Weapon.entries.filter { it.calibre != null && it != Weapon.ROCKET && it != Weapon.LMG }
    private val boxed = Weapon.entries.filter { it.feed == Feed.CLOSED_BOLT }

    private class Moment(val tick: Int, val man: Hold, val hands: Handling, val crouch: Double) {
        val solved = solve(man.pose)
        val palm = solved[Socket.PALM_L].at
        val pouch = solved[Bone.CHEST] * POUCH_ON_CHEST
    }

    /** What is drawn after every tick and halfway to it. He goes down on one knee from the given tick. */
    private fun play(weapon: Weapon, pitch: Double = 0.0, kneel: Int? = null, crouched: Boolean = false): List<Moment> {
        val world = alone().also { it.arm(weapon, minOf(5, weapon.magazine - 1)) }
        if (crouched) world.soldier.stance = Stance.CROUCH
        val recent = Recent(world.soldier.id)
        var ticksDown = 0
        var crouch = if (crouched) 1.0 else 0.0
        return (1..reloadTicks(weapon) + 20).flatMap { tick ->
            Rules.BASE.step(world, Input(reload = tick == 1, stance = Stance.CROUCH.takeIf { tick == kneel }))
            recent.observe(world)
            val was = crouch
            world.soldier.change?.let {
                if (ticksDown == 0) ticksDown = it.ticksLeft + 1
                crouch = 1 - it.ticksLeft.toDouble() / ticksDown
            }
            if (world.soldier.stance == Stance.CROUCH) crouch = 1.0
            if (world.soldier.gun == null) return@flatMap emptyList()
            listOf(0.5, 1.0).map { fraction ->
                val now = was + (crouch - was) * fraction
                val held = hold(weapon, stand(now), now, pitch, AHEAD, dip = recent.dip(fraction))
                val hands = recent.hands(held.pouch, fraction)!!
                Moment(tick, held.with(weapon, hands), hands, now)
            }
        }
    }

    @Test
    fun `both palms are where the work is, on every frame of a reload`() {
        for (weapon in worked) for (pitch in listOf(-30.0, 0.0, 30.0)) for (crouched in listOf(false, true)) for (it in play(weapon, pitch, crouched = crouched)) {
            val said = "$weapon, $pitch up, crouched $crouched, tick ${it.tick}"
            // The wrist gives way last on the box at the side of the SMG, up to 3.7 mm of it.
            assertTrue(gap(it.palm, it.man.gun * it.hands.left.at) < 0.004, "$said: the left palm is ${gap(it.palm, it.man.gun * it.hands.left.at)} m off")
            // Aiming 30 degrees down bends the wrist by 21 on the plain hold. A raised pistol asks the most at the pouch.
            val turned = it.solved[Socket.PALM_L].turn.degreesTo((it.man.gun * it.hands.left).turn)
            assertTrue(turned < if (weapon == Weapon.PISTOL) 30 else 22, "$said: the left palm is turned $turned degrees away from its work")
            assertTrue(it.man.right.metres < 0.001 && gap(it.solved[Socket.PALM_R].at, it.man.gun * it.hands.right) < 0.002, "$said: the right palm is ${it.man.right.metres} m off")
        }
    }

    @Test
    fun `he takes the new box from the pouch on his chest, also while he goes down on one knee`() {
        for (weapon in worked) for (kneel in listOf(null, 5, reloadTicks(weapon) / 3, reloadTicks(weapon) / 2)) {
            val film = play(weapon, kneel = kneel)
            if (kneel != null) assertTrue(film.first().crouch == 0.0 && film.last().crouch == 1.0, "He does not kneel")
            val fetched = film.first { it.hands.box?.fresh == true }
            assertTrue(gap(fetched.palm, fetched.pouch) < 0.02, "$weapon, kneeling from $kneel: ${gap(fetched.palm, fetched.pouch)} m from the pouch")
            // On the way down the whole man moves, so the hand is measured from his chest.
            fun hand(it: Moment) = if (kneel == null) it.palm else it.solved[Bone.CHEST].inverse() * it.palm
            val fastest = film.zipWithNext().maxOf { (a, b) -> gap(hand(a), hand(b)) * 2 }
            assertTrue(fastest < PALM_LIMIT, "$weapon, kneeling from $kneel: the palm goes $fastest m in a tick")
        }
    }

    @Test
    fun `his hand never hangs still during a reload`() {
        for (weapon in worked) {
            val ticks = play(weapon).filterIndexed { i, _ -> i % 2 == 1 }.take(reloadTicks(weapon))
            for (from in 0..ticks.size - 5) {
                val way = (from until from + 4).sumOf { gap(ticks[it].palm, ticks[it + 1].palm) }
                assertTrue(way > 0.006, "$weapon: the palm goes $way m from tick ${from + 1} to ${from + 5}")
            }
        }
    }

    @Test
    fun `his hand never goes through his jacket`() {
        for (weapon in worked) for (crouched in listOf(false, true)) for (moment in play(weapon, crouched = crouched).filterIndexed { i, _ -> i % 4 == 1 }) {
            val near = skinOf(moment.man.pose, setOf(Bone.WAIST, Bone.SPINE, Bone.CHEST)).minBy { gap(it.at, moment.palm) }
            val clear = (moment.palm - near.at) dot near.out
            assertTrue(clear > 0.02, "$weapon, crouched $crouched, tick ${moment.tick}: the middle of the hand is $clear m from the cloth")
        }
    }

    @Test
    fun `the hand on the bolt stays out of his face`() {
        for (pitch in listOf(-30.0, 0.0, 30.0)) for (crouched in listOf(false, true)) {
            // It is nearest when the bolt is all the way back.
            val moment = play(Weapon.SNIPER, pitch, crouched = crouched).first { it.hands.bolt == 1.0 }
            val face = facesOf(moment.man.pose, setOf(Bone.HEAD))
            val near = skinOf(moment.man.pose, gloveOf(Side.RIGHT)).minOf { point ->
                val skin = face.map { it.nearest(point.at) }.minBy { gap(it.at, point.at) }
                if ((point.at - skin.at) dot skin.out < 0) -gap(skin.at, point.at) else gap(skin.at, point.at)
            }
            assertTrue(near > 0.005, "$pitch up, crouched $crouched, tick ${moment.tick}: the glove is $near m from his face")
        }
    }

    @Test
    fun `he keeps his eyes on the enemy while his hands work`() {
        for (weapon in boxed) for (moment in play(weapon)) {
            val nose = moment.solved[Bone.HEAD].turn * Vec3.FORWARD
            assertTrue(nose.y > -0.45 && abs(nose.x) < 0.35, "$weapon, tick ${moment.tick}: his nose points along $nose")
        }
        // He needs the sights when he aims and not when he loads, so his head comes up off the stock.
        for (weapon in boxed - Weapon.PISTOL) {
            val film = play(weapon)
            fun down(it: Moment) = -Math.toDegrees(asin((it.solved[Bone.HEAD].turn * Vec3.FORWARD).y))
            val loading = film.first { it.hands.box!!.fresh }
            assertTrue(down(loading) < down(film[0]) - 8 && down(loading) < 8, "$weapon: ${down(film[0])} degrees down at aim, ${down(loading)} at the pouch")
        }
        // Before the pistol goes back up his face has not moved at all.
        val pistol = play(Weapon.PISTOL)
        assertTrue(pistol.all { (it.solved[Bone.HEAD].turn * Vec3.FORWARD).y > -0.05 })
    }

    @Test
    fun `a gun sinks a little to be loaded, comes back to his eye, and the pistol comes in to his chest`() {
        for (weapon in boxed) {
            val film = play(weapon)
            fun far(it: Moment) = gap(it.man.gun.at, it.solved[Bone.CHEST].at)
            val loading = film.first { it.hands.box!!.fresh }
            val sunk = film[0].man.gun.at.y - loading.man.gun.at.y
            assertTrue(sunk in 0.02..0.25, "$weapon sinks $sunk m")
            assertTrue(Misses(weapon, film.last().man).eyeMm < 1, "$weapon does not come back to his eye")
            if (weapon == Weapon.PISTOL) assertTrue(far(loading) < far(film[0]) - 0.12, "It stays at arm's length")
        }
    }
}
