package app.sherdil.actors.walk

import app.sherdil.actors.walk.Joint.*
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Each fault is put into an otherwise clean walk, and only the measures it really disturbs may notice. */
class MeasureTest {
    private val dt = 1 / 60.0
    private val clean = List(97, ::walking)

    @Test fun `a clean walk passes every measure`() {
        assertEquals(emptySet(), noticed(clean), "${Measure(clean, dt).acceleration()}")
        val support = Measure(clean, dt).support()
        assertEquals(1.0, support.left + support.right - support.both, 1e-9)
        assertEquals(0.0, support.neither)
        assertTrue(support.both in 0.2..0.4, "$support")
        assertEquals(32 * dt * 1000, Measure(clean, dt).shortestPlant()!!.value, 1e-6)
    }

    @Test fun `a slow creep adds up over the whole plant`() {
        val creep = List(60) { stand().move(LEFT_BALL, P3(0.0001 * it, 0.0, 0.0)) }
        assertWorst(5.9, 59, LEFT_BALL, Measure(creep, dt).slide())
        // There and back again must not cancel out.
        val sway = listOf(-0.004, 0.0, 0.004).map { stand().move(RIGHT_HEEL, P3(it, 0.0, 0.0)) }
        assertWorst(8.0, 2, RIGHT_HEEL, Measure(sway, dt).slide())
    }

    @Test fun `a new plant may be somewhere else`() {
        val lifted = stand().copy(loaded = setOf(RIGHT_HEEL))
        val take = listOf(stand(), lifted, stand(left = P3(-0.1, 0.0, -0.5)))
        assertEquals(0.0, Measure(take, dt).slide().value, 1e-9)
    }

    @Test fun `a take without contacts cannot pass as steady`() {
        assertFailsWith<IllegalStateException> { Measure(clean.map { it.copy(loaded = emptySet()) }, dt).slide() }
    }

    @Test fun `a loaded foot in the air is found`() {
        val take = clean.change(20) { it.copy(loaded = it.loaded + LEFT_TOE + RIGHT_TOE) }
        val worst = Measure(take, dt).hover()
        assertEquals(20, worst.frame)
        assertEquals(RIGHT_TOE, worst.joint)
        assertTrue(worst.value > 30, "$worst")
    }

    @Test fun `a hip drop is found and scaled to the display rate`() {
        val take = List(6) { stand(height = if (it < 3) 0.86 else 0.84) }
        assertWorst(20.0, 3, PELVIS, Measure(take, dt).pelvisStep())
        assertWorst(10.0, 3, PELVIS, Measure(take, 1 / 30.0).pelvisStep())
    }

    @Test fun `one popped elbow is found although its bones keep their length`() {
        val take = clean.change(40) {
            // Swing the elbow round the line from shoulder to wrist.
            val line = it[RIGHT_WRIST] - it[RIGHT_SHOULDER]
            val out = it[RIGHT_ELBOW] - it[RIGHT_SHOULDER]
            val way = line.unit()
            val along = way * (out dot way)
            it.put(RIGHT_ELBOW, it[RIGHT_SHOULDER] + along + (way cross (out - along)))
        }
        assertEquals(setOf("speed", "acceleration"), noticed(take))
        assertEquals(RIGHT_ELBOW, Measure(take, dt).acceleration().joint)
        assertEquals(41, Measure(take, dt).acceleration().frame, "The way back is the sharpest turn")
        assertTrue(Measure(take, dt).speed().frame in 40..41)
    }

    @Test fun `a jump of the whole body shows only in the world`() {
        val take = List(9) { stand().shift(P3(if (it < 5) 0.0 else 0.3, 0.0, 0.0)) }
        assertEquals(0.0, Measure(take, dt).acceleration().value, 1e-6)
        assertEquals(5, Measure(take, dt).acceleration(inWorld = true).frame)
        assertEquals(18.0, Measure(take, dt).speed(inWorld = true).value, 1e-6)
    }

    @Test fun `a locked knee is found`() {
        // The leg is as long as thigh and shin together.
        val take = List(5) { stand(height = if (it == 2) TOP else 0.86) }
        val worst = Measure(take, dt).leastBend()
        assertEquals(2, worst.frame)
        assertEquals(0.0, worst.value, 0.5)
    }

    @Test fun `a knee that bends backwards is negative`() {
        val take = clean.change(30) { it.mirrorKnee(RIGHT_HIP, RIGHT_KNEE, RIGHT_ANKLE) }
        val worst = Measure(take, dt).leastBend()
        assertEquals(30, worst.frame)
        assertEquals(RIGHT_KNEE, worst.joint)
        assertTrue(worst.value < -10, "$worst")
        assertEquals(180.0, Measure(take, dt).kneeOffToes().value, 1.0)
        assertEquals(0.0, Measure(take, dt).boneError(clean[0]).value, 1e-6)
    }

    @Test fun `a deep bend and a knee that leaves its toes are found`() {
        val low = List(5) { stand(height = if (it == 3) 0.45 else 0.86) }
        val worst = Measure(low, dt).mostBend()
        assertEquals(3, worst.frame)
        assertTrue(worst.value > 100, "$worst")

        val foot = stand()
        val turned = foot.put(LEFT_TOE, foot[LEFT_HEEL] + P3(-0.27, 0.0, 0.0))
        assertWorst(90.0, 1, LEFT_KNEE, Measure(listOf(foot, turned, foot), dt).kneeOffToes(), 1.0)
    }

    @Test fun `a foot in line with the shin leaves the hips to say where the knee belongs`() {
        fun pointed(figure: Figure) = figure[LEFT_ANKLE].let { ankle ->
            figure.put(LEFT_HEEL, ankle).put(LEFT_TOE, ankle + (ankle - figure[LEFT_KNEE]).unit() * 0.2)
        }
        val wrong = stand().mirrorKnee(LEFT_HIP, LEFT_KNEE, LEFT_ANKLE)
        assertTrue(Measure(List(3) { pointed(stand()) }, dt).leastBend().value > 10)
        assertTrue(Measure(List(3) { pointed(wrong) }, dt).leastBend().value < -10)
    }

    @Test fun `a stretched bone is found`() {
        val take = clean.change(12) { it.move(CROWN, P3(0.0, 0.03, 0.0)) }
        assertEquals(setOf("bone", "acceleration"), noticed(take))
        assertWorst(30.0, 12, CROWN, Measure(take, dt).boneError())
    }

    @Test fun `a toe below ground is found`() {
        val take = clean.change(5) { it.move(LEFT_TOE, P3(0.0, -0.02 - it[LEFT_TOE].y, 0.0)) }
        assertWorst(20.0, 5, LEFT_TOE, Measure(take, dt).sunk())
    }

    @Test fun `a stair edge through the middle of the sole is found`() {
        val step = { _: Double, z: Double -> if (z in -0.10..-0.03) 0.05 else 0.0 }
        val worst = Measure(List(3) { stand() }, dt, step).sunk()
        assertEquals(50.0, worst.value, 1e-6)
        assertTrue(worst.joint in setOf(LEFT_BALL, RIGHT_BALL), "$worst")
        assertEquals(0.0, Measure(List(3) { stand() }, dt, step).hover().value, 1e-6, "The joints alone touch correctly")
    }

    @Test fun `flight and flickering plants are found`() {
        val air = clean.mapIndexed { f, it -> if (f in 10..12 || f in 50..54) it.copy(loaded = emptySet()) else it }
        assertWorst(5 * dt * 1000, 54, PELVIS, Measure(air, dt).flight())
        assertEquals(8 / 97.0, Measure(air, dt).support().neither, 1e-9)

        val flicker = clean.mapIndexed { f, it -> if (f % 2 == 0) it else it.copy(loaded = emptySet()) }
        assertEquals(dt * 1000, Measure(flicker, dt).shortestPlant()!!.value, 1e-9)
        assertNull(Measure(List(9) { stand() }, dt).shortestPlant())
    }

    @Test fun `crossed feet are negative whichever way he faces`() {
        val crossed = stand(left = P3(0.05, 0.0, -0.3), right = P3(-0.05, 0.0, 0.3))
        for (figure in listOf(crossed, crossed.faceEast())) {
            val worst = Measure(listOf(stand(), figure, stand()), dt).feetApart()
            assertEquals(1, worst.frame)
            assertEquals(-100.0, worst.value, 1e-6)
        }
        assertEquals(200.0, Measure(List(3) { stand().faceEast() }, dt).feetApart().value, 1e-6)
    }

    @Test fun `boots that pass through each other are found`() {
        val take = listOf(stand(), stand(left = P3(0.07, 0.0, 0.0)), stand())
        val worst = Measure(take, dt).legsApart()
        assertEquals(1, worst.frame)
        assertEquals(30.0, worst.value, 1e-6)
    }

    @Test fun `a number that is not a number is refused`() {
        val take = clean.change(7) { it.move(HEAD, P3(0.0, Double.NaN, 0.0)) }
        val problem = assertFailsWith<IllegalArgumentException> { Measure(take, dt) }
        assertEquals("HEAD is nowhere at frame 7", problem.message)
    }

    private fun assertWorst(value: Double, frame: Int, joint: Joint, worst: Worst, within: Double = 1e-6) {
        assertEquals(value, worst.value, within, "$worst")
        assertEquals(frame to joint, worst.frame to worst.joint)
    }

    /** The measures that call this take a bad level walk. */
    private fun noticed(take: List<Figure>) = with(Measure(take, dt)) {
        mapOf(
            "slide" to (slide().value > 1),
            "hover" to (hover().value > 1),
            "pelvis" to (pelvisStep().value > 15),
            "speed" to (speed().value > 6),
            "acceleration" to (acceleration().value > 120),
            "straight" to (leastBend().value < 5),
            "bent" to (mostBend().value > 95),
            "knee" to (kneeOffToes().value > 30),
            "bone" to (boneError(clean[0]).value > 1),
            "sunk" to (sunk().value > 1),
            "flight" to (flight().value > 0),
            "flicker" to (shortestPlant()!!.value < 100),
            "crossed" to (feetApart().value < 50),
            "touching" to (legsApart().value < 90),
        ).filterValues { it }.keys
    }

    /** Walks north at a steady 1.4 m/s with flat feet: 32 frames of plant, then 16 of swing. */
    private fun walking(f: Int): Figure {
        val step = 48
        val metres = 1.4 * step * dt
        fun foot(late: Int): Pair<P3, Boolean> {
            val t = f + step - late
            val swing = ((t % step - 31.0) / 17).coerceAtLeast(0.0)
            val eased = swing * swing * swing * (10 + swing * (6 * swing - 15))
            val high = 16 * swing * swing * (1 - swing) * (1 - swing)
            return P3(0.0, 0.08 * high, -(t / step + eased) * metres) to (swing == 0.0)
        }
        val (left, leftDown) = foot(0)
        val (right, rightDown) = foot(step / 2)
        // Half of the plant lies behind the hips and half before them.
        val hips = -(f + step - 15.5) * metres / step
        val figure = stand(0.80, P3(-0.1, left.y, left.z), P3(0.1, right.y, right.z - metres / 2), hips)
        return figure.copy(loaded = figure.loaded.filter { if (it.name.startsWith("LEFT")) leftDown else rightDown }.toSet())
    }

    /** Faces north with flat feet at the given ankles' ground points. */
    private fun stand(height: Double = 0.86, left: P3 = P3(-0.1, 0.0, 0.0), right: P3 = P3(0.1, 0.0, 0.0), z: Double = 0.0): Figure {
        val joints = mutableMapOf(
            PELVIS to P3(0.0, height, z), CHEST to P3(0.0, height + 0.35, z), NECK to P3(0.0, height + 0.5, z),
            HEAD to P3(0.0, height + 0.6, z), CROWN to P3(0.0, height + 0.75, z), FACE to P3(0.0, height + 0.6, z - 0.1),
            LEFT_SHOULDER to P3(-0.2, height + 0.45, z), LEFT_ELBOW to P3(-0.22, height + 0.2, z + 0.05), LEFT_WRIST to P3(-0.2, height, z - 0.1),
            RIGHT_SHOULDER to P3(0.2, height + 0.45, z), RIGHT_ELBOW to P3(0.22, height + 0.2, z + 0.05), RIGHT_WRIST to P3(0.2, height, z - 0.1),
        )
        for ((side, at) in listOf(-1 to left, 1 to right)) {
            val leg = Joint.entries.filter { it.name.startsWith(if (side < 0) "LEFT" else "RIGHT") }
            val hip = P3(0.1 * side, height - 0.04, z)
            val ankle = at + P3(0.0, 0.08, 0.0)
            val line = ankle - hip
            val half = line * 0.5
            // Thigh and shin are equally long, so the knee lies in front of the middle.
            val out = sqrt((BONE * BONE - (half dot half)).coerceAtLeast(0.0))
            val front = (P3(1.0, 0.0, 0.0) cross line).unit()
            val points = listOf(hip, hip + half + front * out, ankle, at + P3(0.0, 0.0, 0.05), at + P3(0.0, 0.0, -0.15), at + P3(0.0, 0.0, -0.22))
            joints += leg.take(6).zip(points)
        }
        return Figure(joints, setOf(LEFT_HEEL, LEFT_BALL, RIGHT_HEEL, RIGHT_BALL))
    }

    private fun List<Figure>.change(frame: Int, how: (Figure) -> Figure) = mapIndexed { f, it -> if (f == frame) how(it) else it }
    private fun Figure.put(joint: Joint, at: P3) = copy(joints = joints + (joint to at))
    private fun Figure.move(joint: Joint, by: P3) = put(joint, this[joint] + by)
    private fun Figure.shift(by: P3) = copy(joints = joints.mapValues { it.value + by })
    private fun Figure.faceEast() = copy(joints = joints.mapValues { (_, at) -> P3(-at.z, at.y, at.x) })
    private fun Figure.mirrorKnee(hip: Joint, knee: Joint, ankle: Joint): Figure {
        val way = (this[ankle] - this[hip]).unit()
        val out = this[knee] - this[hip]
        val along = way * (out dot way)
        return put(knee, this[hip] + along * 2.0 - out)
    }

    private companion object {
        /** Thigh and shin, and the pelvis height at which both are in one line. */
        const val BONE = 0.40
        const val TOP = 0.08 + 2 * BONE + 0.04
    }
}
