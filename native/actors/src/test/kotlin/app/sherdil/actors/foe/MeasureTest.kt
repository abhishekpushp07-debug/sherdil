package app.sherdil.actors.foe

import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Placement
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.Socket
import app.sherdil.actors.rig.smooth
import app.sherdil.actors.rig.solve
import app.sherdil.actors.rig.turnX
import app.sherdil.actors.rig.turnY
import app.sherdil.actors.rig.turnZ
import app.sherdil.rules.Cover
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Each fault is put into an otherwise clean fall, and only the measures it really disturbs may notice. */
class MeasureTest {
    private val still = 1.0

    /** The clean fall is stiff, so it is always out of order. That measure has its own tests. */
    private fun noticed(take: List<FoeMoment>, ground: (Vec2) -> Double = { 0.0 }, cover: List<Cover> = emptyList(), size: Size? = null) =
        Measure(take, ground = ground, cover = cover, size = size).findings(still).filter { it.bad && it.name != "order" }.map { it.name }.toSet()

    private fun late(change: (FoeMoment) -> FoeMoment) = plank { f, moment -> if (f >= 60) change(moment) else moment }

    private fun Carried.moved(by: Vec3) = Carried(weapon, Frame(frame.at + by, frame.turn))

    @Test fun `a clean fall passes every measure`() {
        assertEquals(emptySet(), noticed(plank()))
        assertEquals(still, Measure(plank()).settles(), 0.05)
    }

    @Test fun `a clean fall passes anywhere on the map`() {
        val there = Placement(Vec3(20.0, 3.0, 30.0), 2.0)
        assertEquals(emptySet(), noticed(plank(at = there), ground = { 3.0 }, size = Size(60.0, 60.0)))
    }

    @Test fun `a knee that bends the wrong way is found`() {
        val worst = Measure(listOf(tipped(0.0).with(turn = Bone.SHIN_R to turnX(20.0)))).pastLimits()
        assertEquals("SHIN_R", worst.part)
        assertEquals(20.0, worst.value, 0.1)
    }

    @Test fun `a chest in the ground is found although every joint is above it`() {
        val low = late { it.with(by = Vec3(0.0, -0.05, 0.0)) }
        val worst = Measure(low).sunk()
        assertEquals(50.0, worst.value, 8.0)
        val man = solve(low.last().pose, low.last().placement)
        assertTrue(listOf(Bone.PELVIS, Bone.SPINE, Bone.CHEST, Bone.HEAD).all { man[it].at.y > 0.03 })
        assertTrue("sunk" in noticed(low))
    }

    @Test fun `lying level on a slope is found, uphill and downhill`() {
        val up = Measure(plank(), ground = { at -> 0.3 * at.y })
        assertTrue(up.sunk(72..72).value > 300, "${up.sunk(72..72)}")
        val down = Measure(plank(), ground = { at -> -0.3 * at.y })
        // Head and forearm stick out over the edge together, and the jacket decides which of them is higher.
        assertTrue(down.floats().part in listOf("HEAD", "FOREARM_L"), "${down.floats()}")
        assertTrue(down.floats().value > 300, "${down.floats()}")
        // A gun laid level lies wrong on ground that tips along its barrel.
        assertEquals(16.7, up.gunTilt()!!, 0.1)
    }

    @Test fun `a gun in the ground is found`() {
        val worst = Measure(late { it.with(gun = it.gun!!.moved(Vec3(0.0, -0.06, 0.0))) }).sunk()
        assertEquals("GUN", worst.part)
        assertTrue(worst.value > 50, "$worst")
    }

    @Test fun `a slow slide along the ground adds up`() {
        // Half a millimetre a frame shows in no other measure.
        val creeping = plank(120) { f, moment -> if (f > 60) moment.with(by = Vec3(0.0005 * (f - 60), 0.0, 0.0)) else moment }
        assertEquals(29.5, Measure(creeping).slide().value, 1.5)
        assertEquals(setOf("slide", "stirs"), noticed(creeping))
        // There and back again must not cancel out.
        val swaying = plank(120) { f, moment -> if (f > 60) moment.with(by = Vec3(0.02 * sin((f - 60) * 0.2), 0.0, 0.0)) else moment }
        assertEquals(40.0, Measure(swaying).slide().value, 3.0)
    }

    @Test fun `a boot may slip a little until his hips are down, and not after`() {
        // Two centimetres and a half, from the third frame on.
        fun slipped(bone: Bone, from: Int): List<Finding> {
            val stands = List(100) { f -> if (f < 60) tipped(0.0) else tipped(1.0) }
            return Measure(stands.mapIndexed { f, moment -> moment.with(by = Vec3(0.0025 * (f - from).coerceIn(0, 10), 0.0, 0.0)) }).run {
                assertEquals(60, hipsDown())
                listOf(Finding("all", slide(frames = 0..59) { it == bone }, 20.0)) + findings(1.5).filter { it.name.endsWith("slide") && it.name != "gun slide" }
            }
        }
        val before = slipped(Bone.FOOT_R, 2)
        assertEquals(25.0, before[0].worst.value, 0.5)
        assertEquals(listOf("all"), before.filter { it.bad }.map { it.name })
        assertEquals(listOf("slide"), slipped(Bone.FOOT_R, 70).filter { it.bad }.map { it.name })
    }

    @Test fun `the stop of a dropped gun is no kick of the man`() {
        val jumps = plank { f, moment -> if (f >= 30) moment.with(gun = moment.gun!!.moved(Vec3(0.1, 0.0, 0.0))) else moment }
        assertTrue(Measure(jumps).kick().value > 5)
        assertEquals(emptySet(), noticed(jumps).minus("gun slide"))
    }

    @Test fun `a gun that slides is found once it is free`() {
        val sliding = plank { f, moment -> if (f < 60) moment.with(gun = moment.gun!!.moved(Vec3(0.004 * (60 - f), 0.0, 0.0))) else moment }
        assertEquals(0.0, Measure(sliding).slide().value, 2.0)
        val worst = Measure(sliding).slide(gunFrom = 0)
        assertEquals("GUN", worst.part)
        assertEquals(240.0, worst.value, 5.0)
    }

    @Test fun `a gun that skids after it is on the ground is a finding of its own`() {
        assertEquals(setOf("gun slide"), noticed(plank { f, moment -> moment.with(gun = moment.gun!!.moved(Vec3(0.004 * maxOf(0, 40 - f), 0.0, 0.0))) }))
        // While he holds it, it goes where he goes.
        val held = List(73) { f -> tipped(0.0).let { it.with(by = Vec3(0.01 * f, 0.0, 0.0), gun = Carried(it.gun!!.weapon, Frame(solve(it.pose)[Socket.PALM_R].at + Vec3(0.01 * f, 0.0, 0.0)))) } }
        assertEquals(held.size, Measure(held).letsGo())
        val dropped = held.mapIndexed { f, moment -> if (f < 30) moment else moment.with(gun = held[30].gun) }
        assertEquals(35, Measure(dropped).letsGo(), "it is 5 cm behind his hand")
    }

    @Test fun `hips, chest or head that rise again are found`() {
        fun up(f: Int) = if (f in 60..72) 0.06 * sin((f - 60) * Math.PI / 12) else 0.0
        val bounce = Measure(plank(90) { f, moment -> moment.with(by = Vec3(0.0, up(f), 0.0)) }).bounces()
        assertEquals(60.0, bounce.value, 4.0)
        assertEquals(66, bounce.frame)
        // His head lies back on the ground, and then he lifts it.
        val nod = Measure(plank(90) { f, moment -> moment.with(turn = Bone.HEAD to turnX(if (f in 64..70) -25.0 else 15.0)) }).bounces()
        assertEquals("HEAD", nod.part)
        assertTrue(nod.value > 20, "$nod")
        assertTrue("bounces" in noticed(plank(90) { f, moment -> moment.with(by = Vec3(0.0, up(f), 0.0)) }))
    }

    @Test fun `a roll toward his side is no bounce`() {
        val rolling = plank(120) { f, moment -> if (f <= 60) moment else rolled(moment, smooth(0.0, 40.0, f - 60.0) * 25) }
        assertTrue(Measure(rolling).bounces().value < 20, "${Measure(rolling).bounces()}")
    }

    @Test fun `each part out of its turn is found and named`() {
        val good = Measure(folding()).order()!!
        assertTrue(good.late.second < 0, "$good")
        for ((part, fall) in listOf("KNEES" to folding(knees = 0.6), "HIPS" to folding(hips = 0.6), "HANDS" to folding(hands = 0.0))) {
            val late = Measure(fall).order()!!.late
            assertEquals(part, late.first)
            assertTrue(late.second > 0.05, "$late")
            assertTrue(Measure(fall).findings(1.35).single { it.name == "order" }.bad)
        }
        assertEquals("KNEES", Measure(plank()).order()!!.late.first, "a stiff man never bends his knees")
        assertNull(Measure(List(73) { tipped(1.0) }).order(), "a man who lies has no way to fall")
    }

    /** Turned about the length of his body, and set down again on the skin that is lowest then. */
    private fun rolled(moment: FoeMoment, degrees: Double): FoeMoment {
        val turned = FoeMoment(moment.pose.copy().also { it[Bone.PELVIS] = it[Bone.PELVIS] * turnY(degrees); for (arm in listOf(Bone.UPPER_ARM_R, Bone.UPPER_ARM_L)) it[arm] = turnX(90.0) * it[arm] }, moment.placement, moment.gun)
        val lift = Measure(listOf(turned.with(by = Vec3(0.0, -1.0, 0.0), gun = Carried(moment.gun!!.weapon, Frame(Vec3(3.0, 1.0, 0.0)))))).sunk().value / 1000 - 1
        return turned.with(by = Vec3(0.0, lift, 0.0))
    }

    @Test fun `a jump of the whole man for good is found`() {
        assertEquals(setOf("speed", "kick", "leg kick"), noticed(plank { f, moment -> if (f >= 55) moment.with(by = Vec3(0.3, 0.0, 0.0)) else moment }))
    }

    @Test fun `a jump of only the gun is found`() {
        val worst = Measure(plank { f, moment -> if (f >= 30) moment.with(gun = moment.gun!!.moved(Vec3(0.3, 0.0, 0.0))) else moment }).kick()
        assertEquals(30, worst.frame)
        assertTrue(worst.part in setOf("GUN", "MUZZLE"), "$worst")
        assertEquals(18.0, worst.value, 0.1)
    }

    @Test fun `a popped wrist is found although nothing moves far`() {
        val popped = plank { f, moment -> if (f == 30) moment.with(turn = Bone.HAND_L to turnZ(-30.0)) else moment }
        assertEquals(setOf("turn", "twitch", "kick"), noticed(popped))
        assertEquals(30.0, Measure(popped).turn().value, 3.0)
    }

    @Test fun `a body that stops dead is found`() {
        assertEquals(setOf("kick"), noticed(plank { f, _ -> tipped(minOf(1.0, 0.06 * f)) }))
    }

    @Test fun `the frame rate does not change what is found`() {
        assertEquals(Measure(plank()).speed().value, Measure(plank(145, 1 / 120.0), 1 / 120.0).speed().value, 0.02)
        assertEquals(Measure(plank()).turn().value, Measure(plank(145, 1 / 120.0), 1 / 120.0).turn().value, 0.05)
        assertEquals(Measure(plank()).kick().value, Measure(plank(145, 1 / 120.0), 1 / 120.0).kick().value, 0.1)
    }

    @Test fun `a hand that still moves after the end is found`() {
        val moving = plank(90) { f, moment -> if (f > 60) moment.with(turn = Bone.HAND_R to turnZ(-(f - 60) * 0.2)) else moment }
        assertEquals(setOf("stirs"), noticed(moving))
        assertTrue(Measure(moving).settles() > 1.3)
        assertFailsWith<IllegalArgumentException>("a take that ends too soon proves no stillness") { Measure(plank(61)).stirs(1.0) }
    }

    @Test fun `a man who never fell is found`() {
        assertEquals(setOf("height", "floats"), noticed(List(73) { tipped(0.0) }))
    }

    @Test fun `a body that hangs above the ground is found`() {
        assertTrue(Measure(late { it.with(by = Vec3(0.0, 0.2, 0.0)) }).floats().value in 200.0..260.0)
    }

    @Test fun `a leg or an arm in the air is found, and a raised knee is not`() {
        val leg = Measure(late { it.with(turn = Bone.THIGH_L to turnX(30.0)) }).floats()
        assertEquals("FOOT_L", leg.part)
        assertTrue(leg.value > 300, "$leg")
        assertEquals("HAND_R", Measure(late { it.with(turn = Bone.FOREARM_R to turnX(70.0)) }).floats().part)
        val knee = Measure(late { it.with(turn = Bone.THIGH_L to turnX(45.0)).with(turn = Bone.SHIN_L to turnX(-89.0)) }).floats()
        assertTrue(knee.value < 60, "$knee")
    }

    @Test fun `a hand on his own belly does not float`() {
        val folded = late { it.with(turn = Bone.UPPER_ARM_R to turnY(75.0)).with(turn = Bone.FOREARM_R to turnX(95.0)) }
        assertTrue(Measure(folded).floats().value < 60)
    }

    @Test fun `a gun in the air is found`() {
        val worst = Measure(late { it.with(gun = it.gun!!.moved(Vec3(0.0, 0.3, 0.0))) }).floats()
        assertEquals("GUN", worst.part)
        assertEquals(300.0, worst.value, 10.0)
    }

    @Test fun `a head in a wall is found, and a man beside it is not`() {
        fun wall(z: Double, kind: CoverKind) = listOf(Cover(1, kind, Shape.Box(-1.0, z, 2.0, 0.3), 0.0))
        assertEquals("HEAD", Measure(plank(), cover = wall(1.6, CoverKind.BRICK_WALL)).inside().part)
        assertTrue("inside" in noticed(plank(), cover = wall(1.6, CoverKind.BRICK_WALL)))
        assertEquals(emptySet(), noticed(plank(), cover = wall(2.2, CoverKind.BRICK_WALL)))
        val tree = listOf(Cover(1, CoverKind.TREE, Shape.Circle(0.0, 1.9, 0.3), 0.0))
        assertTrue(Measure(plank(), cover = tree).inside().value > 50)
    }

    @Test fun `a gun in a wall is found, and only when asked`() {
        val post = listOf(Cover(1, CoverKind.TREE, Shape.Circle(0.75, 0.2, 0.15), 0.0))
        assertEquals("GUN", Measure(plank(), cover = post).inside().part)
        assertEquals(0.0, Measure(plank(), cover = post).inside(gun = false).value)
    }

    @Test fun `a man over the edge of the map is found`() {
        val worst = Measure(plank(at = Placement(Vec3(5.0, 0.0, 9.0))), size = Size(10.0, 10.0)).inside()
        assertTrue(worst.value > 700, "$worst")
        assertEquals("HEAD", worst.part)
    }

    @Test fun `a rifle through his chest is found, and one far away too`() {
        val through = tipped(1.0).let { it.with(gun = Carried(it.gun!!.weapon, Frame(Vec3(0.0, 0.14, 1.3), turnY(90.0)))) }
        assertTrue(Measure(listOf(through)).gunInMan().value > 50, "${Measure(listOf(through)).gunInMan()}")
        // Only the thin barrel pierces him here.
        val barrel = tipped(1.0).let { it.with(gun = Carried(it.gun!!.weapon, Frame(Vec3(0.55, 0.03, 1.25), turnY(90.0)))) }
        assertTrue(Measure(listOf(barrel)).gunInMan().value > 10, "${Measure(listOf(barrel)).gunInMan()}")
        assertEquals(setOf("gun away"), noticed(plank { _, moment -> moment.with(gun = moment.gun!!.moved(Vec3(2.0, 0.0, 0.0))) }))
        assertNull(Measure(listOf(FoeMoment(through.pose, through.placement, null))).gunAway())
    }

    @Test fun `a short gun that slips between two corners of his skin is found`() {
        val gun = Carried(Weapon.SMG, Frame(Vec3(0.0534, 0.1641, 0.7462), turnY(351.55) * turnZ(90.0)))
        val worst = Measure(listOf(plank().last().let { FoeMoment(it.pose, it.placement, gun) })).gunInMan()
        assertEquals(79.0, worst.value, 8.0)
    }

    @Test fun `a rifle that stands on its muzzle is found`() {
        val standing = late { it.with(gun = Carried(it.gun!!.weapon, Frame(Vec3(0.75, 0.62, 0.6), turnX(-90.0)))) }
        assertEquals(90.0, Measure(standing).gunTilt()!!, 0.1)
    }

    @Test fun `the same fall elsewhere is no different, and its mirror is`() {
        assertEquals(0.0, difference(plank(), plank(at = Placement(Vec3(9.0, 1.0, 4.0), 1.0))), 1e-6)
        // Something that ends early goes on lying there.
        assertEquals(0.0, difference(plank(), plank(200)), 1e-6)
        val bent = plank { _, moment -> moment.with(turn = Bone.FOREARM_L to turnX(10.0)) }
        assertTrue(difference(plank(), bent) in 0.1..2.0, "${difference(plank(), bent)}")
        assertTrue(difference(plank(), List(73) { tipped(0.0) }) > 40)
    }

    @Test fun `a broken number cannot pass`() {
        assertFailsWith<IllegalArgumentException> { Measure(listOf(tipped(0.0).with(by = Vec3(Double.NaN, 0.0, 0.0)))) }
    }

    @Test fun `the cost sees both the start and the frames`() {
        fun busy(micros: Int) { val end = System.nanoTime() + micros * 1000L; while (System.nanoTime() < end) Thread.onSpinWait() }
        val cost = cost(men = 3, seconds = 0.2) { busy(200); { _ -> busy(50); tipped(1.0) } }
        assertTrue(cost.startMicros >= 600 && cost.frameMicros >= 150 && cost.frameBytes > 3000, "$cost")
    }
}
