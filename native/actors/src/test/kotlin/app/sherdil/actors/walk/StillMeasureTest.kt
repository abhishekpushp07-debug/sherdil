package app.sherdil.actors.walk

import app.sherdil.actors.rig.AT_EASE
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Digit
import app.sherdil.actors.rig.Placement
import app.sherdil.actors.rig.Helper
import app.sherdil.actors.rig.Pose
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.bend
import app.sherdil.actors.rig.foot
import app.sherdil.actors.rig.forearm
import app.sherdil.actors.rig.hand
import app.sherdil.actors.rig.heel
import app.sherdil.actors.rig.joint
import app.sherdil.actors.rig.palette
import app.sherdil.actors.rig.palm
import app.sherdil.actors.rig.shape
import app.sherdil.actors.rig.shin
import app.sherdil.actors.rig.solve
import app.sherdil.actors.rig.thigh
import app.sherdil.actors.rig.toe
import app.sherdil.actors.rig.toeTip
import app.sherdil.actors.rig.turnX
import app.sherdil.actors.rig.turnY
import app.sherdil.actors.rig.turnZ
import app.sherdil.actors.rig.upperArm
import app.sherdil.actors.rig.tools.SOLDIER
import app.sherdil.actors.rig.tools.merged
import kotlin.math.PI
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import app.sherdil.actors.rig.Measure as RigMeasure
import app.sherdil.actors.rig.Side as BodySide

/** Each fault is put into a sound take, and only the measures it really disturbs may notice. */
class StillMeasureTest {
    private val dt = 1 / 120.0
    private val sides = BodySide.entries

    /** He stands at ease on both boots and shifts his weight gently from side to side. */
    private val clean = List(13) { standing(0.01 * sin(it * dt * PI)) }

    private fun measure(take: List<Still>, seconds: Double = dt, ground: (Double, Double) -> Double = { _, _ -> 0.0 }) =
        StillMeasure(take, seconds, take.indices.map { it / 4L }, ground)

    @Test fun `a sound stand passes every measure`() {
        assertEquals(emptySet(), noticed(clean))
        assertEquals(1.555, measure(clean).headHeights().first(), 0.005)
        assertTrue(measure(clean).helmetHeights().all { it in 1.76..1.79 }, "${measure(clean).helmetHeights()}")
    }

    @Test fun `sound rests on every part of him pass`() {
        for ((name, still) in listOf("kneeling" to kneeling(), "on all fours" to onAllFours(), "prone" to prone(), "sitting" to sitting(), "on his back" to onBack())) {
            val it = measure(List(5) { still })
            println("$name: off part ${it.offPart()}, hover ${it.hover()}, sunk ${it.sunk()}, unsupported ${it.unsupported()}, limits ${it.beyondLimits()}, crossed ${it.crossed()}, head ${it.headHeights()[0]}")
            assertTrue(it.offPart().value < 15, "$name ${it.offPart()}")
            assertTrue(it.hover().value < 10, "$name ${it.hover()}")
            assertTrue(it.sunk().value < 1, "$name ${it.sunk()}")
            assertEquals(0.0, it.unsupported().value, 1e-9, name)
            assertTrue(it.beyondLimits().value < 0.01, "$name ${it.beyondLimits()}")
            // Trouser legs side by side just touch.
            assertTrue(it.crossed().value < 10, "$name ${it.crossed()}")
        }
    }

    @Test fun `every part is told from its neighbours`() {
        // The right place under the wrong name.
        fun away(still: Still, wrong: Load, right: Load) = measure(List(3) { Still(still.pose, still.placement, mapOf(wrong to still.loads.getValue(right))) }).offPart()
        val left = BodySide.LEFT
        val right = BodySide.RIGHT
        for ((still, wrong, at) in listOf(
            Triple(clean[0], Load(Prop.HEEL, left), Load(Prop.TOE, left)), Triple(clean[0], Load(Prop.TOE, left), Load(Prop.TOE, right)),
            Triple(kneeling(), Load(Prop.TOE, left), Load(Prop.KNEE, left)), Triple(onAllFours(), Load(Prop.ELBOW, right), Load(Prop.PALM, right)),
            Triple(prone(), Load(Prop.PALM, right), Load(Prop.ELBOW, right)), Triple(sitting(), Load(Prop.BACK, null), Load(Prop.SEAT, null)),
            Triple(onBack(), Load(Prop.SEAT, null), Load(Prop.BACK, null)),
        )) {
            val worst = away(still, wrong, at)
            assertTrue(worst.value > 60, "$wrong at the place of $at: $worst")
        }
    }

    @Test fun `a slow creep adds up over one carry, and a new carry may be elsewhere`() {
        val creep = clean.mapIndexed { f, it -> it.move(TOE, Vec3(0.0005 * f, 0.0, 0.0)) }
        assertFault(6.0, 12, "TOE RIGHT", measure(creep).slide())
        assertEquals(setOf("slide"), noticed(creep))

        val step = clean.mapIndexed { f, it -> if (f < 6) it else if (f == 6) it.without(TOE) else it.move(TOE, Vec3(0.02, 0.0, 0.0)) }
        assertEquals(0.0, measure(step).slide().value, 1e-9)
    }

    @Test fun `a body that slips over a place that stays is found on the skin`() {
        val drag = List(9) { f -> standing(0.0).let { Still(it.pose, Placement(Vec3(0.002 * f, 0.0, 0.0)), it.loads) } }
        assertEquals(0.0, measure(drag).slide().value, 1e-9)
        assertEquals(0.002 / dt, measure(drag).contactSpeed(Prop.HEEL, Prop.TOE).value, 1e-4)
        assertTrue(measure(clean).contactSpeed(Prop.HEEL, Prop.TOE).value < 0.05)
    }

    @Test fun `a back may roll but not drag`() {
        val still = onBack()
        fun lying(f: Int, way: Double) = still.let {
            Still(it.pose, Placement(it.placement.feet + Vec3(way * f, 0.0, 0.0)), it.loads.mapValues { (_, at) -> at + Vec3(way * f, 0.0, 0.0) })
        }
        val drag = measure(List(5) { lying(it, 0.01) })
        assertFault(40.0, 4, "SEAT", drag.slide())
        assertEquals(0.01 / dt, drag.contactSpeed().value, 1e-3)
        assertEquals("BACK", drag.contactSpeed().part)

        // The ground turns under him like a wheel that rolls on, so the skin below stands still.
        val degrees = 2.0
        val lying = lyingPose()
        /** A share of 1 rolls along as a wheel does, and 0 spins on the spot. */
        fun turning(share: Double) = List(5) { f ->
            val pose = lying.copy().apply { this[Bone.PELVIS] = turnZ(-degrees * (f - 2)) * this[Bone.PELVIS] }
            val low = lowest(pose, Bone.CHEST)
            // A wheel as high as the trunk's middle moves by its height times the turn.
            val high = Bone.PELVIS.rest.y + pose.pelvis.y - low.y
            val ahead = share * high * Math.toRadians(degrees) * (f - 2)
            Still(pose, Placement(Vec3(ahead, -low.y, 0.0)), mapOf(Load(Prop.BACK, null) to Vec3(ahead + low.x, 0.0, low.z)))
        }
        val rolling = turning(1.0)
        val speed = high(rolling) * Math.toRadians(degrees) / dt
        val slip = measure(rolling).contactSpeed().value
        println("rolling at $speed m/s slips at $slip m/s")
        assertTrue(slip < 0.05 * speed, "$slip of $speed")
        assertEquals(speed, measure(turning(0.0)).contactSpeed().value, 0.1 * speed)
        assertEquals(0.0, measure(rolling).slide().value)
    }

    @Test fun `a sunk and a floating man are found with the part to look at`() {
        val sunk = clean.change(5) { it.lift(-0.02) }
        assertEquals(20.0, measure(sunk).sunk().value, 1.0)
        assertEquals(5, measure(sunk).sunk().frame)
        assertTrue(measure(sunk).sunk().part.let { it.startsWith("FOOT") || it.startsWith("TOE") }, "${measure(sunk).sunk()}")

        val floating = clean.change(7) { it.lift(0.03) }
        // His toe caps already curve up by 2 mm.
        assertEquals(30.0, measure(floating).hover().value, 3.0)
        assertEquals(7, measure(floating).hover().frame)
        assertTrue(measure(floating).offPart().value > 25)
        assertEquals(0.0, measure(floating).offGround().value, 1e-9)
    }

    @Test fun `the ground may be a slope or a step`() {
        val step = measure(clean, ground = { _, z -> if (z < -0.1) 0.05 else 0.0 })
        assertEquals(50.0, step.sunk().value, 2.0)
        assertTrue(step.sunk().part.startsWith("TOE") || step.sunk().part.startsWith("FOOT"), "${step.sunk()}")
        assertTrue(step.hover().value < 1)
        assertEquals(50.0, step.offGround().value, 1e-6)
        assertEquals("TOE", step.offGround().part.take(3))
        assertEquals(1.555 - 0.4, measure(clean, ground = { _, _ -> 0.4 }).headHeights()[0], 0.005)
    }

    @Test fun `a man who leans past his boots is found, and for how long`() {
        val one = clean.map { it.copyOf(loads = it.loads.filterKeys { load -> load.side == BodySide.RIGHT }) }
        val worst = measure(one).unsupported()
        // The boot carries 4.5 cm to each side of its middle, and his weight is over the middle of him.
        assertEquals((solve(AT_EASE)[Bone.FOOT_R].at.x - 0.045) * 1000, worst.value, 12.0, "$worst")
        assertEquals(clean.size * dt * 1000, measure(one).tipping().value, 1e-6)

        // For one frame he is 30 cm ahead of what carries him.
        val lean = clean.change(4) { it.copyOf(placement = Placement(Vec3(0.0, 0.0, -0.3))) }
        assertEquals(4, measure(lean).unsupported().frame)
        assertTrue(measure(lean).unsupported().value > 60, "${measure(lean).unsupported()}")
        assertEquals(dt * 1000, measure(lean).tipping().value, 1e-6)
    }

    @Test fun `time in the air is found`() {
        val air = clean.mapIndexed { f, it -> if (f in 2..3 || f in 6..9) it.copyOf(loads = emptyMap()) else it }
        assertFault(4 * dt * 1000, 9, "nothing", measure(air).aloft())
        assertEquals(setOf("aloft", "tipping"), noticed(air))
        assertFailsWith<IllegalStateException> { measure(clean.map { it.copyOf(loads = emptyMap()) }).slide() }
    }

    @Test fun `hips that go before the hand are found`() {
        // His knees and boots carry him while the hips travel forward over ground that a palm takes only afterwards.
        val still = onAllFours()
        fun crawl(hips: Double, palm: Boolean) = still.let {
            val back = it.loads.filterKeys { load -> load.prop == Prop.KNEE || load.prop == Prop.TOE }
            val hand = Load(Prop.PALM, BodySide.RIGHT)
            Still(it.pose, Placement(it.placement.feet + Vec3(0.0, 0.0, -hips)), if (palm) back + (hand to it.loads.getValue(hand)) else back)
        }
        val late = measure(listOf(crawl(0.0, false), crawl(0.15, false), crawl(0.3, false), crawl(0.3, true)))
        val good = measure(listOf(crawl(0.0, false), crawl(0.0, false), crawl(0.0, true), crawl(0.3, true)))
        assertEquals(3, late.early().frame)
        assertEquals("PALM RIGHT", late.early().part)
        assertTrue(late.early().value > 150, "${late.early()}")
        assertEquals(0.0, good.early().value, 1e-9)
    }

    @Test fun `one popped elbow is found, and does not fade as the frames get closer`() {
        fun elbow(turn: Double, seconds: Double, popped: Boolean): StillMeasure {
            val frames = 13
            return StillMeasure(List(frames) { f ->
                val smooth = 30 + 20 * sin(f * seconds * 6)
                standing(0.0).let { it.copyOf(pose = it.pose.copy().apply { bend(Bone.FOREARM_R, flex = smooth + if (popped && f >= 6) turn else 0.0) }) }
            }, seconds, List(frames) { it / 4L })
        }
        val far = elbow(6.0, 1 / 60.0, true)
        val near = elbow(6.0, 1 / 240.0, true)
        assertEquals(6, near.pop().frame)
        assertTrue(near.pop().part.endsWith("_R") || near.pop().part.endsWith("_R socket"), "${near.pop()}")
        assertEquals(far.pop().value, near.pop().value, 3.0)
        assertTrue(near.pop().value > 20, "${near.pop()}")
        assertTrue(near.acceleration().value > 10 * far.acceleration().value, "${far.acceleration()} ${near.acceleration()}")
        assertTrue(elbow(0.0, 1 / 240.0, false).pop().value < 0.1)
        assertEquals(elbow(0.0, 1 / 60.0, false).acceleration().value, elbow(0.0, 1 / 240.0, false).acceleration().value, 12.0)
    }

    @Test fun `a jump of the whole man shows only in the world`() {
        val jump = clean.mapIndexed { f, it -> if (f < 6) it else it.copyOf(placement = Placement(Vec3(0.12, 0.0, 0.0))) }
        assertTrue(measure(jump).acceleration().value < 5, "${measure(jump).acceleration()}")
        assertEquals(6, measure(jump).acceleration(inWorld = true).frame)
        assertEquals(0.12 / dt, measure(jump).speed(inWorld = true).value, 0.1)
        assertEquals(90.0, measure(jump).pop(inWorld = true).value, 1.0)
    }

    @Test fun `only a jump where two ticks meet is a seam`() {
        fun jump(at: Int) = measure(clean.mapIndexed { f, it -> if (f < at) it else it.copyOf(placement = Placement(Vec3(0.02, 0.0, 0.0))) }).seam()
        // Frames 0 to 3 belong to tick 0, and 4 to 7 to tick 1.
        assertEquals(20.0, jump(4).value, 0.5)
        assertEquals(4, jump(4).frame)
        assertTrue(jump(6).value < 0.5, "${jump(6)}")
        assertFailsWith<IllegalStateException> { StillMeasure(clean, dt, clean.indices.map { it.toLong() }).seam() }
    }

    @Test fun `joints beyond their travel are found in degrees`() {
        fun limit(how: Pose.() -> Unit) = measure(clean.change(3) { it.copyOf(pose = it.pose.copy().apply(how)) }).beyondLimits()
        assertFault(12.0, 3, "SHIN_L", limit { this[Bone.SHIN_L] = turnX(12.0) }, 0.01)
        assertFault(10.0, 3, "FOREARM_R", limit { this[Bone.FOREARM_R] = turnX(160.0) }, 0.01)
        assertFault(15.0, 3, "WAIST", limit { this[Bone.WAIST] = turnX(-50.0) }, 0.01)
        assertTrue(measure(clean).beyondLimits().value < 0.01)
    }

    @Test fun `limbs that pass through him are found`() {
        fun crossed(how: Pose.() -> Unit) = measure(clean.change(2) { it.copyOf(pose = it.pose.copy().apply(how)) }).crossed()
        val arm = crossed { bend(Bone.UPPER_ARM_R, flex = 25.0); this[Bone.FOREARM_R] = turnX(90.0); this[Bone.UPPER_ARM_R] = turnZ(0.0) * turnY(90.0) }
        assertTrue(arm.frame == 2 && arm.part.startsWith("FOREARM_R through") && arm.value > 60, "$arm")
        val belly = crossed { bend(Bone.THIGH_R, flex = 150.0, aside = -15.0); bend(Bone.WAIST, flex = 35.0); bend(Bone.SPINE, flex = 30.0) }
        assertTrue(belly.part.startsWith("THIGH_R through") && belly.value > 60, "$belly")
        val legs = crossed { bend(Bone.THIGH_R, aside = -14.0); bend(Bone.THIGH_L, aside = -14.0) }
        assertTrue(legs.part.endsWith("_L") && legs.value > 60, "$legs")
        assertEquals(0.0, measure(clean).crossed().value, "${measure(clean).crossed()}")
    }

    @Test fun `a take that cannot be measured is refused`() {
        assertFailsWith<IllegalArgumentException> { StillMeasure(clean, dt, listOf(0L)) }
        assertFailsWith<IllegalArgumentException> { StillMeasure(clean, dt, clean.indices.map { -it.toLong() }) }
        val broken = clean.change(7) { it.copyOf(placement = Placement(Vec3(Double.NaN, 0.0, 0.0))) }
        assertEquals("PELVIS is nowhere at frame 7", assertFailsWith<IllegalArgumentException> { measure(broken) }.message)
    }

    /** The measures that call this take of a standing man bad. */
    private fun noticed(take: List<Still>) = with(measure(take)) {
        mapOf(
            "slide" to (slide().value > 1), "contact" to (contactSpeed(*Prop.entries.toTypedArray()).value > 0.05),
            "part" to (offPart().value > 15), "hover" to (hover().value > 3), "ground" to (offGround().value > 1), "sunk" to (sunk().value > 3),
            "unsupported" to (unsupported().value > 0), "tipping" to (tipping().value > 0), "aloft" to (aloft().value > 0), "early" to (early().value > 0),
            "speed" to (speed(inWorld = true).value > 1), "acceleration" to (acceleration(inWorld = true).value > 20), "pop" to (pop(inWorld = true).value > 1),
            "seam" to (seam().value > 1), "limits" to (beyondLimits().value > 0.01), "crossed" to (crossed().value > 0),
        ).filterValues { it }.keys
    }

    // Poses are set by hand from the skeleton's own lengths, and put on the ground by the lowest skin.

    private val whole = merged(SOLDIER)

    /** The lowest skin that hangs mostly on a bone and the cloth helpers at its joint, or on anything. */
    private fun lowest(pose: Pose, bone: Bone? = null): Vec3 {
        val skin = RigMeasure.skin(whole.shape(), palette(pose)).positions
        val v = (0 until whole.vertices).filter { bone == null || (0..3).filter { k -> whole.joints[it * 4 + k] in bone.joints }.sumOf { k -> whole.weights[it * 4 + k].toDouble() } > 0.5 }.minBy { skin[it * 3 + 1] }
        return Vec3(skin[v * 3].toDouble(), skin[v * 3 + 1].toDouble(), skin[v * 3 + 2].toDouble())
    }

    private val Bone.joints get() = listOf(joint) + Helper.entries.filter { it.at == this }.map { it.joint }

    private fun high(take: List<Still>) = take[2].let { Bone.PELVIS.rest.y + it.pose.pelvis.y + it.placement.feet.y }

    private fun standing(sway: Double): Still {
        val pose = AT_EASE.copy().apply { bend(Bone.HEAD, flex = sway * 100); bend(Bone.CHEST, aside = sway * 100) }
        val man = solve(pose)
        // Under heel and ball, a little inside the sole.
        fun under(p: Vec3, z: Double) = Vec3(p.x, 0.0, p.z + z)
        return Still(pose, Placement(), sides.flatMap { listOf(Load(Prop.HEEL, it) to under(man[heel(it)].at, -0.02), Load(Prop.TOE, it) to under(man[toeTip(it)].at, 0.03)) }.toMap())
    }

    /** Lowers a pose until its lowest skin touches, then rests it on the named points, each straight down from where it is. */
    private fun rest(pose: Pose, vararg on: Pair<Load, Vec3>): Still {
        val placed = Placement(Vec3(0.0, -lowest(pose).y, 0.0))
        return Still(pose, placed, on.associate { (load, at) -> load to Vec3(at.x, 0.0, at.z) })
    }

    /** The pose of a family in which two parts are equally low, found between two angles. */
    private fun level(a: Bone, b: Bone, from: Double, to: Double, family: (Double) -> Pose): Pose {
        fun over(angle: Double) = family(angle).let { lowest(it, a).y - lowest(it, b).y }
        val sign = if (over(from) > 0) 1 else -1
        check(over(to) * sign < 0) { "$a and $b do not meet: ${over(from)} ${over(to)}" }
        var low = from
        var high = to
        repeat(14) { ((low + high) / 2).let { if (over(it) * sign > 0) low = it else high = it } }
        return family(low)
    }

    private fun kneeling(): Still {
        val pose = level(Bone.TOE_R, Bone.SHIN_R, -90.0, -120.0) { knee ->
            AT_EASE.copy().apply { for (side in sides) { this[thigh(side)] = turnX(0.0); this[shin(side)] = turnX(knee); this[foot(side)] = turnX(-45.0) } }
        }
        val man = solve(pose)
        return rest(pose, *sides.flatMap { listOf(Load(Prop.KNEE, it) to man[shin(it)].at, Load(Prop.TOE, it) to lowest(pose, toe(it))) }.toTypedArray())
    }

    private fun onAllFours(): Still {
        val back = kneeling().pose
        val pose = level(Bone.HAND_R, Bone.SHIN_R, -60.0, -95.0) { lean ->
            Pose().apply {
                this[Bone.PELVIS] = turnX(lean)
                for (side in sides) {
                    this[thigh(side)] = turnX(-lean); this[shin(side)] = back[shin(side)]; this[foot(side)] = back[foot(side)]
                    this[upperArm(side)] = turnX(12.0 - lean)
                    // The palms turn to the rear and the wrists fold back, so they lie flat with the fingers ahead.
                    bend(forearm(side), twist = 80.0)
                    bend(hand(side), flex = -69.0)
                    curl(side, Digit.THUMB, -40.0)
                }
            }
        }
        val man = solve(pose)
        return rest(pose, *sides.flatMap { listOf(
            Load(Prop.KNEE, it) to man[shin(it)].at, Load(Prop.TOE, it) to lowest(pose, toe(it)), Load(Prop.PALM, it) to man[palm(it)].at,
        ) }.toTypedArray())
    }

    private fun prone(): Still {
        val pose = level(Bone.TOE_R, Bone.FOREARM_R, -70.0, -100.0) { lean ->
            Pose().apply {
                this[Bone.PELVIS] = turnX(lean)
                this[Bone.WAIST] = turnX(8.0); this[Bone.SPINE] = turnX(8.0); this[Bone.CHEST] = turnX(8.0)
                for (side in sides) { this[foot(side)] = turnX(-40.0); this[upperArm(side)] = turnX(65.0); this[forearm(side)] = turnX(90.0) }
            }
        }
        val man = solve(pose)
        return rest(pose, *sides.flatMap { listOf(Load(Prop.ELBOW, it) to man[forearm(it)].at, Load(Prop.TOE, it) to lowest(pose, toe(it))) }.toTypedArray())
    }

    private fun sitting(): Still {
        val pose = level(Bone.FOOT_R, Bone.THIGH_R, 80.0, 110.0) { hip -> 
            Pose().apply { for (side in sides) { this[thigh(side)] = turnX(hip); this[shin(side)] = turnX(-30.0); bend(upperArm(side), flex = 40.0, aside = 10.0); bend(forearm(side), flex = 40.0) } }
        }
        val man = solve(pose)
        return rest(pose, Load(Prop.SEAT, null) to man[Bone.PELVIS].at, *sides.map { Load(Prop.HEEL, it) to man[heel(it)].at }.toTypedArray())
    }

    /** Flat on his back with his head up, his arms a little out and his knees drawn up. */
    private fun lyingPose() = level(Bone.PELVIS, Bone.CHEST, 70.0, 110.0) { lean ->
        Pose().apply {
            this[Bone.PELVIS] = turnX(lean)
            bend(Bone.NECK, flex = 30.0)
            for (side in sides) { bend(upperArm(side), flex = 20.0, aside = 15.0); this[thigh(side)] = turnX(60.0); this[shin(side)] = turnX(-90.0) }
        }
    }

    private fun onBack(): Still = lyingPose().let { rest(it, Load(Prop.BACK, null) to lowest(it, Bone.CHEST), Load(Prop.SEAT, null) to lowest(it, Bone.PELVIS)) }

    private fun assertFault(value: Double, frame: Int, part: String, fault: Fault, within: Double = 1e-6) {
        assertEquals(value, fault.value, within, "$fault")
        assertEquals(frame to part, fault.frame to fault.part)
    }

    private fun List<Still>.change(frame: Int, how: (Still) -> Still) = mapIndexed { f, it -> if (f == frame) how(it) else it }
    private fun Still.copyOf(pose: Pose = this.pose, placement: Placement = this.placement, loads: Map<Load, Vec3> = this.loads) = Still(pose, placement, loads)
    private fun Still.move(load: Load, by: Vec3) = copyOf(loads = loads + (load to loads.getValue(load) + by))
    private fun Still.without(load: Load) = copyOf(loads = loads - load)
    private fun Still.lift(by: Double) = copyOf(placement = Placement(placement.feet + Vec3(0.0, by, 0.0), placement.heading))

    private companion object {
        val TOE = Load(Prop.TOE, BodySide.RIGHT)
    }
}
