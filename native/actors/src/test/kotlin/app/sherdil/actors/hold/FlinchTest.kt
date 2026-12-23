package app.sherdil.actors.hold

import app.sherdil.actors.hold.tools.FOUR_SIDES
import app.sherdil.actors.hold.tools.Round
import app.sherdil.actors.hold.tools.Struck
import app.sherdil.actors.hold.tools.playerCamera
import app.sherdil.actors.hold.tools.stand
import app.sherdil.actors.hold.tools.wounded
import app.sherdil.actors.hold.tools.yard
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.foot
import app.sherdil.actors.rig.toe
import app.sherdil.actors.rig.tools.HELMET
import app.sherdil.actors.rig.turnY
import app.sherdil.rules.Cause
import app.sherdil.rules.FireMode
import app.sherdil.rules.HEAD_DAMAGE
import app.sherdil.rules.Input
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.Weapon.INSAS
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The wound comes on this tick. A film has two moments for each tick, and the wound shows most on the fifth tick after it. */
private const val HURT = 40
private const val WORST = (HURT + 5) * 2 - 1

class FlinchTest {
    private val north = FOUR_SIDES.getValue("front")
    private fun once(round: Round): (Int) -> List<Round> = { if (it == HURT) listOf(round) else emptyList() }

    /** How he goes meanwhile. With his fire held he only aims. */
    private val ways = mapOf(
        "stands" to { _: Int -> Input(holdFire = true) },
        "walks ahead" to { _: Int -> Input(holdFire = true, my = -0.5) },
        "walks aside" to { _: Int -> Input(holdFire = true, mx = 0.5) },
        "crouches" to { tick: Int -> Input(holdFire = true, stance = if (tick == 1) Stance.CROUCH else null) },
        "walks crouched" to { tick: Int -> Input(holdFire = true, my = -0.5, stance = if (tick == 1) Stance.CROUCH else null) },
    )

    private fun everyWay(each: (String, List<Struck>, Map<String, List<Struck>>) -> Unit) {
        for ((way, input) in ways) for (foe in listOf(false, true)) {
            each("$way, ${if (foe) "gun up" else "gun down"}", yard(foe = foe).wounded(70, input), FOUR_SIDES.mapValues { (_, from) -> yard(foe = foe).wounded(70, input, once(Round(from))) })
        }
    }

    private fun lean(man: Struck) = (man.body[Bone.CHEST].turn * Vec3.UP).let { Vec3(it.x, 0.0, it.z) }

    @Test
    fun `Flinch · his back bends the way the round went on all four sides, and his place and his boots stay with the walk`() = everyWay { way, still, all ->
        for ((side, struck) in all) {
            val name = "$side, $way"
            val from = FOUR_SIDES.getValue(side)
            val away = Vec3(-from.x, 0.0, -from.y).unit()
            val bent = lean(struck[WORST]) - lean(still[WORST])
            assertTrue((bent dot away) > 0.15 && (bent dot away) > 0.9 * bent.length, "$name: his back bends by $bent")
            for ((was, now) in still.zip(struck)) {
                assertEquals(was.placement, now.placement, name)
                for (leg in Side.entries) for (bone in listOf(foot(leg), toe(leg))) {
                    val off = gap(was.body[bone].at, now.body[bone].at)
                    assertTrue(off < 1e-6 && was.body[bone].turn.degreesTo(now.body[bone].turn) < 1e-3, "$name: $bone is $off m and ${was.body[bone].turn.degreesTo(now.body[bone].turn)} degrees off on tick ${now.tick}")
                }
                // Before the wound and half a second after it he is the same man.
                if (now.tick < HURT || now.tick > HURT + 16) assertEquals(was.eyes, now.eyes, "$name, tick ${now.tick}")
            }
        }
    }

    /** At 720 lines, as for the recoil. What goes toward him or away hardly shows from there. */
    @Test
    fun `Flinch · the player sees every wound, and every side in another way`() = everyWay { way, still, all ->
        fun points(man: Struck) = listOf(Bone.HEAD, Bone.UPPER_ARM_L, Bone.UPPER_ARM_R).map { playerCamera().pixel(man.body[it].at - man.placement.feet, 1280, 720) }
        val shifts = all.mapValues { (_, struck) -> points(still[WORST]).zip(points(struck[WORST])) { a, b -> (b.first - a.first) to (b.second - a.second) } }
        for ((side, shift) in shifts) {
            val most = shift.maxOf { hypot(it.first, it.second) }
            assertTrue(most >= 4.0, "$side, $way: $shift")
            for ((other, its) in shifts) if (other != side) {
                val apart = shift.zip(its) { a, b -> hypot(a.first - b.first, a.second - b.second) }.max()
                assertTrue(apart >= 4.0, "$way: $side and $other are only $apart pixels apart")
            }
        }
    }

    @Test
    fun `Flinch · both palms stay on every gun, wherever he aims and wherever the rounds come from`() {
        var short = 0
        for (weapon in Weapon.entries) for (crouch in listOf(0.0, 1.0)) for (pitch in listOf(-45.0, -20.0, 0.0, 20.0, 45.0)) {
            for (bearing in AIM_RANGES.getValue(weapon).let { listOf(it.least, it.best, it.most) }) for (raised in listOf(0.0, 1.0)) for (dip in listOf(0.0, 1.0)) {
                fun man(flinch: Flinch) = hold(weapon, stand(crouch), crouch, pitch, bearing, raised, dip, flinch = flinch)
                // The sniper's rifle hangs 5 mm out of his left hand already when he aims down 20 degrees and has it lowered.
                val calm = man(Flinch.NONE).palmGap
                if (calm > 0.001) short++
                for (turn in 0..7) {
                    val gap = man(Flinch(turnY(turn * 45.0) * Vec3.FORWARD * 1.4)).palmGap
                    assertTrue(gap < maxOf(0.001, calm + 1e-9), "$weapon, crouch $crouch, $pitch up, $bearing aside, raised $raised, dip $dip, from ${turn * 45}: $gap m")
                }
            }
        }
        assertTrue(short <= 8, "$short poses miss without any wound")
    }

    private fun degrees(a: Vec3, b: Vec3) = Math.toDegrees(acos((a dot b).coerceIn(-1.0, 1.0)))

    @Test
    fun `Flinch · the barrel keeps its line through every shot of a fight, also with a hit on every tick`() {
        for (weapon in listOf(INSAS, Weapon.AK, Weapon.LMG, Weapon.PISTOL, Weapon.SHOTGUN)) {
            val mode = if (FireMode.AUTO in weapon.modes) FireMode.AUTO else null
            val still = yard(weapon, foe = true).wounded(100, { Input(mode = mode) })
            val struck = yard(weapon, foe = true).wounded(100, { Input(mode = mode) }) { if (it in 20..80) listOf(Round(FOUR_SIDES.values.elementAt(it / 7 % 4))) else emptyList() }
            assertEquals(still.map { it.shot }, struck.map { it.shot }, "$weapon")
            assertTrue(struck.count { it.shot && it.tick in 21..90 } > 1, "$weapon hardly fires")
            for ((was, now) in still.zip(struck)) {
                assertTrue(degrees(was.barrel, now.barrel) < 1e-4, "$weapon, tick ${now.tick}: the barrel is ${degrees(was.barrel, now.barrel)} degrees off")
                assertTrue(now.man.palmGap < 0.001, "$weapon, tick ${now.tick}: a palm is ${now.man.palmGap} m off")
            }
            assertTrue(still.zip(struck).maxOf { (was, now) -> gap(was.eyes, now.eyes) } > 0.05, "$weapon: nothing shows")
        }
    }

    @Test
    fun `Flinch · with the gun down no wound raises it`() {
        for (weapon in Weapon.entries) for ((side, from) in FOUR_SIDES) {
            val still = yard(weapon).wounded(70, ways.getValue("stands"))
            val struck = yard(weapon).wounded(70, ways.getValue("stands"), once(Round(from, damage = 90.0)))
            for ((was, now) in still.zip(struck)) {
                assertEquals(was.raised, now.raised, "$weapon, $side")
                val muzzle = SOCKETS.getValue(weapon).muzzle
                assertTrue((now.gun * muzzle).y - (was.gun * muzzle).y < 0.03, "$weapon, $side, tick ${now.tick}: the muzzle rises ${(now.gun * muzzle).y - (was.gun * muzzle).y} m")
            }
        }
    }

    private val helmet = HELMET.places.toList().chunked(3).map { (x, y, z) -> Vec3(x.toDouble(), y.toDouble(), z.toDouble()) - Bone.HEAD.rest }

    @Test
    fun `Flinch · behind sandbags his helmet stays under the edge, wherever a round or a blast comes from`() {
        for (weapon in listOf(INSAS, Weapon.PISTOL, Weapon.SNIPER)) for (turn in 0..7) for (damage in listOf(25.0, 90.0)) {
            val angle = Math.toRadians(turn * 45.0)
            val from = Vec2(10 * sin(angle), -10 * cos(angle))
            val still = yard(weapon, bags = true).wounded(90, { Input(aad = true, reload = it == 60) })
            val struck = yard(weapon, bags = true).wounded(90, { Input(aad = true, reload = it == 60) }) { if (it in 30..70 && it % 8 == 0) listOf(Round(from, damage, cause = Cause.BLAST)) else emptyList() }
            assertTrue(struck.drop(40).all { it.ducked })
            for (now in struck.drop(40)) {
                val top = now.body[Bone.HEAD].let { head -> helmet.maxOf { (head * it).y } }
                assertTrue(top < 1.0, "$weapon, from ${turn * 45}, tick ${now.tick}: his helmet is $top m up")
            }
            assertTrue(still.zip(struck).maxOf { (was, now) -> gap(was.eyes, now.eyes) } > 0.03, "$weapon, from ${turn * 45}: nothing shows")
        }
    }

    @Test
    fun `Flinch · more harm bends him more, a round in the helmet throws his head, and a fall is only a small bow`() {
        val still = yard().wounded(70, ways.getValue("stands"))
        fun film(round: Round) = yard().wounded(70, ways.getValue("stands"), once(round))
        for ((side, from) in FOUR_SIDES) {
            val bends = listOf(8.0, 25.0, 70.0).map { (lean(film(Round(from, it))[WORST]) - lean(still[WORST])).length }
            assertTrue(bends[1] > 1.25 * bends[0] && bends[2] > 1.15 * bends[1], "$side: $bends")
            val away = Vec3(-from.x, 0.0, -from.y).unit()
            fun nod(round: Round) = Math.toDegrees(asin((film(round)[WORST].body[Bone.HEAD].turn * Vec3.UP) dot away)) - Math.toDegrees(asin((still[WORST].body[Bone.HEAD].turn * Vec3.UP) dot away))
            val common = nod(Round(from))
            // The rules take 2.2 times as much for the head, so the other round is as hard.
            val hard = nod(Round(from, 25.0 * HEAD_DAMAGE))
            val inHead = nod(Round(from, head = true))
            assertTrue(common > 5 && inHead > 1.4 * hard, "$side: his head nods $common degrees, $hard for a hard round and $inHead for one in the helmet")
        }
        val fall = lean(film(Round(Vec2(0.0, 0.0), cause = Cause.FALL))[WORST]) - lean(still[WORST])
        assertTrue(fall.z < -0.04 && fall.length < 0.6 * (lean(film(Round(north))[WORST]) - lean(still[WORST])).length + 0.1, "$fall")
    }

    private val points = listOf<(Struck) -> Vec3>({ it.eyes }, { it.gun.at }, { it.body[Bone.HAND_L].at })
    private val elbows = listOf<(Struck) -> Vec3>({ it.body[Bone.FOREARM_L].at }, { it.body[Bone.FOREARM_R].at })

    /** The most that any of these goes in one tick, beside what the walk and the aim do. */
    private fun List<Struck>.jerk(still: List<Struck>, points: List<(Struck) -> Vec3>) = points.maxOf { at ->
        indices.filter { it % 2 == 1 }.zipWithNext { a, b -> ((at(this[b]) - at(still[b])) - (at(this[a]) - at(still[a]))).length }.max()
    }

    /** One hard round moves his head by up to 8 cm in a tick. An elbow goes farther where the arm was nearly straight. */
    @Test
    fun `Flinch · two hits at any distance, and one on every tick, go on from each other without a jump`() {
        for (weapon in listOf(INSAS, Weapon.PISTOL)) for (foe in listOf(false, true)) for (input in listOf(ways.getValue("stands"), ways.getValue("walks ahead"))) {
            val still = yard(weapon, foe).wounded(90, input)
            fun check(name: String, rounds: (Int) -> List<Round>) {
                val struck = yard(weapon, foe).wounded(90, input, rounds)
                val (most, elbow) = struck.jerk(still, points) to struck.jerk(still, elbows)
                assertTrue(most < 0.12 && elbow < 0.14, "$weapon, $name: $most m in one tick, and an elbow $elbow m")
            }
            for ((one, first) in FOUR_SIDES) for ((two, second) in FOUR_SIDES) for (after in listOf(0, 1, 2, 4, 7, 11, 15)) {
                check("$one, then $two $after ticks later") { listOfNotNull(Round(first, 90.0).takeIf { _ -> it == HURT }, Round(second, 90.0).takeIf { _ -> it == HURT + after }) }
            }
            check("on every tick") { if (it in 20..70) listOf(Round(FOUR_SIDES.values.elementAt(it % 4), 90.0)) else emptyList() }
        }
    }

    @Test
    fun `Flinch · with every gun in his hands his back bends well to every side`() {
        for (weapon in Weapon.entries) for (way in listOf("stands", "crouches")) for (foe in listOf(false, true)) {
            val still = yard(weapon, foe).wounded(50, ways.getValue(way))
            for ((side, from) in FOUR_SIDES) {
                val struck = yard(weapon, foe).wounded(50, ways.getValue(way), once(Round(from)))
                val bent = (lean(struck[WORST]) - lean(still[WORST])).length
                assertTrue(bent > 0.16, "$weapon, $side, $way: his back bends by $bent")
            }
        }
    }
}
