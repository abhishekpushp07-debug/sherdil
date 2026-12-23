package app.sherdil.actors.foe

import app.sherdil.actors.rig.*
import app.sherdil.actors.walk.Walker
import app.sherdil.rules.Cause
import app.sherdil.rules.Cover
import app.sherdil.rules.CoverKind
import app.sherdil.rules.DT
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Terrain
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.ZoneTerrain
import app.sherdil.rules.fingerprint
import app.sherdil.rules.forward
import app.sherdil.rules.plus
import app.sherdil.rules.row
import app.sherdil.rules.times
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import app.sherdil.actors.rig.Placement

class YieldTest {
    /** What he is in the middle of when it begins. */
    private enum class Middle(val speed: Double = 0.0, val stance: Stance = Stance.STAND) {
        WATCHING, AIMING, FIRING, HIT, CROUCHED(stance = Stance.CROUCH), CROUCHED_AIMING(stance = Stance.CROUCH), WALKING(1.6), RUNNING(4.0)
    }

    /** One man in the real world, two pictures a tick. The rules do not play, so the test does what they would do. */
    private class Man(val middle: Middle, val kind: FoeKind = FoeKind.BANDOOKCHI, seed: Long = 0, val id: Long = 1, cover: List<Cover> = emptyList()) {
        val world = World(
            seed = 5, size = Size(60.0, 60.0), soldier = Soldier(0, Vec2(30.0, 50.0), 100.0), nextId = 10,
            foes = listOf(Foe(id, kind, Vec2(30.0, 30.0), 100.0, Routine.Stand).also { it.heading = PI; it.stance = middle.stance }), cover = cover,
        )
        val foe = world.foes[0]
        val body = FoeBody(id, seed)
        val take = ArrayList<FoeMoment>()

        /** What the walk alone does in the same pictures. */
        val bare = ArrayList<FoeMoment>()
        private val walker = Walker(id, seed)
        private var item = -1L
        private var tied = false
        private val aims = middle == Middle.AIMING || middle == Middle.FIRING || middle == Middle.CROUCHED_AIMING

        fun doing() = when {
            tied -> Doing(Deed.TIED, 0, weapon = null, place = Placement(Vec3(foe.pos.x, 0.0, foe.pos.y), foe.heading))
            foe.surrendered -> Doing(Deed.SURRENDER, 0, weapon = null)
            aims -> Doing(Deed.AIM, 0, 1, Vec3(30.0, 1.6, 50.0), kind.weapon)
            else -> Doing(Deed.WATCH, 0, weapon = kind.weapon)
        }

        fun play(ticks: Int, keep: Boolean = true, change: (Int) -> Unit = {}) = apply {
            for (tick in 0 until ticks) {
                val fires = !foe.surrendered && middle == Middle.FIRING && world.tick % 3 == 0L
                Rules.EMPTY.with(Stage.FIRE) {
                    if (!foe.surrendered && foe.hp > 0) foe.pos = foe.pos + forward(foe.heading) * (middle.speed * DT)
                    if (fires) it.events += Event.Shot(id, kind.weapon, foe.pos, Vec2(30.0, 50.0), 0)
                    change(tick)
                }.step(world, Input())
                body.observe(world, doing())
                walker.observe(world)
                if (!keep) continue
                take += listOf(body.sample(0.5)!!, body.sample(1.0)!!)
                bare += listOf(0.5, 1.0).map { walker.sample(it) }.map { FoeMoment(it.pose, it.placement, null) }
            }
        }

        fun start() = play(40, keep = false) { if (middle == Middle.HIT && it == 37) hit() }.also { take += body.sample(1.0)!! }.also { bare += walker.sample(1.0).let { FoeMoment(it.pose, it.placement, null) } }
        fun hit() { world.events += Event.Hit(0, id, foe.pos, 34.0, Cause.BULLET, Vec2(30.0, 50.0), Weapon.INSAS, null, false) }

        /** As `giveUp` of N026 does it. */
        fun giveUp() {
            foe.surrendered = true
            foe.stance = Stance.STAND
            foe.velocity = Vec2(0.0, 0.0)
            item = world.addItem(kind.drops.id, foe.pos, gun = world.newGun(kind.drops))
        }

        fun surrender(ticks: Int = 45) = play(ticks) { if (it == 0) giveUp() }
        fun tie(ticks: Int = 100) = play(ticks) { if (it == 0) { tied = true; world.foes -= foe } }
        fun takeArms(ticks: Int = 30) = play(ticks) { if (it == 0) { foe.surrendered = false; world.items.clear() } }
        val last get() = take.last()
    }

    private fun smoothly(name: String, man: Man) {
        val seen = Measure(man.take)
        val bare = Measure(man.bare)
        for ((what, worst, most) in listOf(
            Triple("limits", seen.pastLimits(), 1.0), Triple("sunk", seen.sunk(), 15.0), Triple("speed", seen.speed(), 13.0),
            Triple("kick", seen.kick(gun = false), 2.5), Triple("leg kick", seen.kick(legs = true), 9.0),
            Triple("turn", seen.turn(), 25.0), Triple("twitch", seen.twitch(), maxOf(12.0, bare.twitch().value + 0.5)),
        )) { assertTrue(worst.value <= most, "$name: $what $worst, at most $most ${Side.entries.map { s -> "ankle ${man.last.joint(foot(s))} knee ${man.last.joint(shin(s))}" }}") }
    }

    private fun FoeMoment.joint(bone: Bone) = solve(pose, placement)[bone].at

    @Test
    fun `Yield · whatever he was doing, he gives up and is tied without a jump`() {
        for (middle in Middle.entries) for (seed in 0L..1L) {
            val man = Man(middle, seed = seed).also { it.start(); it.surrender(); it.tie() }
            smoothly("$middle $seed", man)
        }
    }

    @Test
    fun `Yield · within a second and a quarter both open hands are high beside his head`() {
        for (middle in Middle.entries) {
            val end = Man(middle).also { it.start(); it.surrender(38) }.last
            val head = end.joint(Bone.HEAD)
            for (side in Side.entries) {
                val hand = end.joint(hand(side))
                assertTrue(hand.y > head.y, "$middle $side hand at ${hand.y}, head at ${head.y}")
                assertTrue(hypot(hand.x - head.x, hand.z - head.z) in 0.25..0.55, "$middle $side")
                assertTrue(hypot(end.joint(forearm(side)).x - head.x, end.joint(forearm(side)).z - head.z) > 0.35, "$middle elbow $side")
                val front = solve(end.pose, end.placement)[palm(side)].turn * Vec3(-side.sign, 0.0, 0.0)
                assertTrue(front dot (end.placement.frame.turn * Vec3.FORWARD) > 0.8, "$middle his $side palm shows to the front, $front")
            }
            assertTrue(end.joint(Bone.PELVIS).y > 0.85, "The rules say that he stands")
        }
    }

    @Test
    fun `Yield · his gun leaves his hands and lies where the rules put it until it is taken`() {
        for (kind in FoeKind.entries.distinctBy { it.weapon }) {
            val man = Man(Middle.AIMING, kind).also { it.start(); it.surrender() }
            val gun = assertNotNull(man.last.gun)
            assertEquals(kind.drops, gun.weapon)
            val seen = Measure(man.take)
            assertTrue(hypot(gun.frame.at.x - 30.0, gun.frame.at.z - 30.0) < 0.85, "$kind ${gun.frame.at}")
            assertTrue(gun.frame.at.y < 0.14)
            assertTrue(seen.gunTilt()!! < 10, "$kind ${seen.gunTilt()}")
            assertTrue(seen.gunInMan().value < 10, "$kind ${seen.gunInMan()}")
            assertTrue(seen.sunk().value < 15, "$kind ${seen.sunk()}")
            man.tie()
            assertTrue(Measure(man.take).gunInMan().value < 10, "$kind when he sits, ${Measure(man.take).gunInMan()}")
            assertEquals(gun.frame, man.last.gun!!.frame)
            man.play(1) { man.world.items.clear() }
            assertNull(man.last.gun)
        }
    }

    @Test
    fun `Yield · a tied man sits upright with his hands together behind him, no higher than the rules make him`() {
        for (seed in 0L..5L) {
            val man = Man(Middle.WATCHING, seed = seed).also { it.start(); it.surrender(); it.tie() }
            val end = man.last
            val front = end.placement.frame.turn * Vec3.FORWARD
            val hands = Side.entries.map { end.joint(hand(it)) }
            assertTrue((hands[0] - hands[1]).length < 0.2, "$hands")
            for (hand in hands) assertTrue((hand - end.joint(Bone.SPINE)) dot front < -0.08, "$hand")
            assertTrue(end.joint(Bone.PELVIS).y in 0.12..0.2)
            val knees = Side.entries.map { end.joint(shin(it)).y }
            assertTrue(knees.max() > 0.35, "One knee is up at least, $knees")
            val spine = (end.joint(Bone.NECK) - end.joint(Bone.PELVIS)).unit()
            assertTrue(spine.y > 0.96, "His back is upright, $spine")
            val rest = man.play(400).take.takeLast(800)
            for (moment in rest) {
                val head = solve(moment.pose, moment.placement)[Bone.HEAD]
                assertTrue((head * Vec3(0.0, 0.08, -0.09)).y < Stance.CROUCH.row.eyes, "His eyes are at most as high as those of a crouched man")
                val nod = Math.toDegrees(StrictMath.asin((head.turn * Vec3.FORWARD).y))
                assertTrue(nod in -20.0..5.0, "His head is not bowed, $nod")
            }
            assertTrue(Measure(rest).slide().value < 5, "${Measure(rest).slide()}")
            val far = rest.maxOf { (it.joint(Bone.NECK) - rest[0].joint(Bone.NECK)).length }
            assertTrue(far in 0.005..0.06, "He moves by $far m")
            val looks = rest.map { (solve(it.pose, it.placement)[Bone.HEAD].turn * Vec3.FORWARD) dot (it.placement.frame.turn * Vec3.RIGHT) }
            assertTrue(looks.max() - looks.min() > 0.3, "He looks round")
        }
    }

    @Test
    fun `Yield · tied men who sit side by side are no twins`() {
        val ends = (1L..16L).map { id -> Man(Middle.WATCHING, id = id).also { it.start(); it.surrender(); it.tie() }.last }
        for ((one, two) in ends.zipWithNext()) {
            fun looks(man: FoeMoment) = solve(man.pose, man.placement)[Bone.HEAD] * Vec3(0.0, 0.0, -0.3)
            val apart = maxOf(Bone.entries.maxOf { (one.joint(it) - two.joint(it)).length }, (looks(one) - looks(two)).length)
            assertTrue(apart > 0.1, "Two men differ by $apart m at most")
        }
        val left = ends.count { it.joint(Bone.FOOT_L).z > it.joint(Bone.FOOT_R).z }
        assertTrue(left in 4..12, "$left of 16 lay out the left leg")
    }

    @Test
    fun `Yield · he takes up arms again without a jump`() {
        val man = Man(Middle.WATCHING).also { it.start(); it.surrender(60); it.take.clear(); it.bare.clear(); it.play(2); it.takeArms() }
        smoothly("arms", man)
        assertEquals(Weapon.AK, man.last.gun!!.weapon)
        assertTrue(man.last.joint(Bone.HAND_R).y < 1.3)
    }

    @Test
    fun `Yield · if he dies later he falls from there and the gun stays where it lies`() {
        for (tick in listOf(3, 8, 14, 30, 60)) {
            val man = Man(Middle.AIMING).also { it.start(); it.surrender(tick) }
            val last = man.last
            man.play(50) { man.foe.hp = 0.0 }
            val seen = Measure(man.take)
            val next = man.take[tick * 2 + 1]
            for (bone in Bone.entries) assertTrue((next.joint(bone) - last.joint(bone)).length < 0.06, "$tick $bone")
            assertTrue((next.gun!!.frame.at - last.gun!!.frame.at).length < 0.1, "$tick")
            assertTrue(man.last.joint(Bone.HEAD).y < 0.35)
            assertTrue(man.last.gun!!.frame.at.y < 0.08, "$tick ${man.last.gun!!.frame.at}")
            assertTrue(seen.pastLimits().value < 1.0, "$tick ${seen.pastLimits()}")
        }
    }

    @Test
    fun `Yield · when he dies beside his gun he does not come to lie on it`() {
        for (kind in listOf(FoeKind.BANDOOKCHI, FoeKind.DHAAVA, FoeKind.PEHREDAR)) for (seed in 0L..7L) for (tick in listOf(20, 60)) {
            val man = Man(Middle.AIMING, kind, seed).also { it.start(); it.surrender(tick); it.play(50) { _ -> it.foe.hp = 0.0 } }
            val seen = Measure(man.take.takeLast(3))
            assertTrue(seen.gunInMan().value < 10, "$kind $seed $tick ${seen.gunInMan()}")
        }
    }

    @Test
    fun `Yield · if he dies while he takes up arms the gun falls back to the ground`() {
        for (tick in listOf(1, 4, 9, 14, 17)) for (seed in 0L..2L) {
            val man = Man(Middle.WATCHING, seed = seed).also { it.start(); it.surrender(60); it.take.clear(); it.play(2); it.takeArms(tick) }
            val last = man.last
            val at = man.take.size
            man.play(50) { man.foe.hp = 0.0 }
            assertTrue((man.take[at].gun!!.frame.at - last.gun!!.frame.at).length < 0.12, "$tick $seed")
            for (bone in Bone.entries) assertTrue((man.take[at].joint(bone) - last.joint(bone)).length < 0.06, "$tick $bone")
            val seen = Measure(man.take)
            assertTrue(seen.pastLimits().value < 1 && seen.sunk().value < 15, "$tick $seed ${seen.pastLimits()} ${seen.sunk()}")
            assertTrue(man.last.gun!!.frame.at.y < 0.1 && seen.gunTilt()!! < 25, "$tick $seed ${man.last.gun!!.frame.at} ${seen.gunTilt()}")
            assertTrue(seen.gunInMan().value < 10, "$tick $seed ${seen.gunInMan()}")
        }
    }

    @Test
    fun `Yield · with cover beside him the gun and he himself stay out of it`() {
        val walls = mapOf(
            "right" to Shape.Box(29.3, 28.0, 0.35, 4.0), "left" to Shape.Box(30.35, 28.0, 0.35, 4.0),
            "behind" to Shape.Box(28.0, 29.3, 4.0, 0.35), "ahead" to Shape.Box(28.0, 30.4, 4.0, 0.35),
        )
        for ((where, wall) in walls) for (seed in 0L..2L) {
            val cover = listOf(Cover(50, CoverKind.BRICK_WALL, wall, 100.0))
            val man = Man(Middle.WATCHING, seed = seed, cover = cover).also { it.start(); it.surrender(60); it.tie() }
            val seen = Measure(man.take, cover = cover)
            val end = Measure(man.take.takeLast(3), cover = cover)
            val up = Measure(man.take.subList(110, 120), cover = cover)
            for ((what, worst) in listOf("all" to if (where == "ahead") up.inside() else seen.inside(), "hands up" to up.inside(), "sitting" to end.inside(), "gun in him" to end.gunInMan(), "sunk" to seen.sunk())) {
                assertTrue(worst.value < 15, "wall $where, $seed: $what $worst")
            }
            assertTrue(seen.pastLimits().value < 1 && seen.kick(gun = false).value < 2.5, "wall $where, $seed")
        }
    }

    @Test
    fun `Yield · a man who has left the world stands still`() {
        val man = Man(Middle.RUNNING).also { it.start() }
        man.play(3) { man.world.foes -= man.foe }
        val end = man.last
        for (fraction in listOf(0.0, 0.5)) for (bone in Bone.entries) assertEquals(end.joint(bone), man.body.sample(fraction)!!.joint(bone))
    }

    @Test
    fun `Yield · a loaded game shows him as he is`() {
        val man = Man(Middle.WATCHING).also { it.start(); it.surrender(60) }
        val late = FoeBody(1).also { it.observe(man.world, man.doing()) }
        val there = late.sample(0.5)!!
        for (bone in listOf(Bone.HAND_R, Bone.HAND_L)) assertTrue(there.joint(bone).y > 1.6)
        assertEquals(man.last.gun!!.frame, there.gun!!.frame)
        man.tie()
        val later = FoeBody(1).also { it.observe(man.world, man.doing()) }.sample(0.0)!!
        assertTrue(later.joint(Bone.PELVIS).y < 0.2)
        assertEquals(Vec3(30.0, 0.0, 30.0), later.placement.feet)
    }

    @Test
    fun `Yield · looking leaves the world as it was`() {
        val man = Man(Middle.WATCHING).also { it.start(); it.surrender() }
        val before = man.world.fingerprint()
        repeat(3) { man.body.observe(man.world, man.doing()) }
        FoeBody(1).observe(man.world, man.doing())
        assertEquals(before, man.world.fingerprint())
        val same = Man(Middle.WATCHING).also { it.start(); it.surrender() }
        for (bone in Bone.entries) assertEquals(man.last.joint(bone), same.last.joint(bone))
    }

    @Test
    fun `Yield · on a slope his seat, his boots and his gun are on the ground`() {
        for ((east, south) in listOf(0.0 to 0.15, 0.0 to -0.15, 0.15 to 0.0, -0.15 to 0.1)) {
            val ground = { p: Vec2 -> (p.x - 30) * east + (p.y - 30) * south }
            val world = World(
                seed = 5, size = Size(60.0, 60.0), soldier = Soldier(0, Vec2(30.0, 50.0), 100.0), nextId = 10,
                foes = listOf(Foe(1, FoeKind.BANDOOKCHI, Vec2(30.0, 30.0), 100.0, Routine.Stand).also { it.heading = PI }),
                terrain = object : Terrain by ZoneTerrain(emptyList()) { override fun height(at: Vec2) = ground(at) },
            )
            val foe = world.foes[0]
            val body = FoeBody(1)
            val take = (0 until 160).map { tick ->
                Rules.EMPTY.with(Stage.FIRE) {
                    if (tick == 10) { foe.surrendered = true; world.addItem("ak", foe.pos, gun = world.newGun(Weapon.AK)) }
                    if (tick == 60) world.foes -= foe
                }.step(world, Input())
                body.observe(world, Doing(if (tick < 10) Deed.WATCH else if (tick < 60) Deed.SURRENDER else Deed.TIED, 0, weapon = if (tick < 10) Weapon.AK else null))
                body.sample(1.0)!!
            }
            // On such a slope his boots sink in by up to 43 mm while he stands, in the walk as it is. Sitting must be better.
            val seen = Measure(take.drop(130), dt = DT, ground = ground)
            assertTrue(seen.sunk().value < 15, "$east $south ${seen.sunk()}")
            assertTrue(seen.pastLimits().value < 1, "$east $south ${seen.pastLimits()}")
            val seat = take.last().joint(Bone.PELVIS).let { it.y - ground(Vec2(it.x, it.z)) }
            assertEquals(0.172, seat, 0.02, "$east $south")
        }
    }

    /** About one man in fourteen did, with his fingers or a toe on it. */
    @Test
    fun `Yield · a man who dies with his gun in his hands does not come to lie on it`() {
        for (again in listOf(false, true)) for (seed in 0L..39L) {
            val man = Man(Middle.WATCHING, seed = seed).also { it.start(); if (again) { it.surrender(60); it.play(2); it.takeArms(20) } }
            man.play(50) { man.foe.hp = 0.0 }
            val deep = Measure(man.take.takeLast(3)).gunInMan()
            assertTrue(deep.value < 10, "$again $seed $deep")
        }
    }
}
