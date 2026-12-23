package app.sherdil.actors.walk

import app.sherdil.actors.foe.FoeBody
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.walk.Joint.*
import app.sherdil.rules.Action
import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Gait
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.contains
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A roof and the top of low cover are above the ground of the map, and he stands on them. */
class RaisedTest {
    private val roof = 3.0

    /** The same walk twice, once with a roof under him from [from] to [to]. */
    private fun assertOnTheRoof(ticks: Int, from: Int, to: Int, input: (Int) -> Input) {
        val (below, above) = field() to field()
        val (plain, high) = Walker(0, 7) to Walker(0, 7)
        for (tick in 1..ticks) {
            for (world in listOf(below, above)) Rules.BASE.step(world, input(tick))
            above.soldier.raised = if (tick in from..to) roof else 0.0
            plain.observe(below)
            high.observe(above)
            val up = Vec3.UP * above.soldier.raised
            for (share in listOf(0.25, 0.5, 1.0)) {
                val (low, man) = figure(plain.sample(share)) to figure(high.sample(share))
                assertEquals(low.loaded, man.loaded, "Tick $tick")
                for (joint in Joint.entries) assertTrue((low[joint] + up - man[joint]).length < 1e-9, "$joint at tick $tick is at ${man[joint]}, and on the ground he has it at ${low[joint]}")
            }
            assertEquals(plain.contacts.map { it.copy(at = it.at + up) }, high.contacts, "Tick $tick")
        }
    }

    @Test fun `on a roof he stands on the roof, and his walk goes on when he gets there and when he leaves`() {
        assertOnTheRoof(90, 31, 60) { stick(Gait.WALK) }
        assertOnTheRoof(90, 31, 60) { if (it in 20..70) stick(Gait.RUN) else Input() }
    }

    @Test fun `a foe on a roof is up there with his gun`() {
        val (below, above) = List(2) { field(foes = listOf(ScenarioFoe(5, FoeKind.PEHREDAR, Vec2(40.0, 50.0)))) }
        above.foe(5)!!.raised = roof
        val (low, high) = listOf(below, above).map { world -> FoeBody(5).also { it.observe(world) }.sample(1.0)!! }
        assertEquals(low.placement.feet + Vec3.UP * roof, high.placement.feet)
        assertEquals(low.gun!!.frame.at + Vec3.UP * roof, high.gun!!.frame.at)
    }

    private val bags = Shape.Box(26.0, 28.4, 8.0, 0.6)

    /** He walks up to sandbags 0.6 m thick or stands before them, climbs over them on the tick given, and [during] can happen on the way. */
    private inner class Climb(private val name: String, from: Double, val press: Int, way: Input, during: World.(Action.Climb) -> Unit = {}) {
        private val foe = ScenarioFoe(5, FoeKind.PEHREDAR, Vec2(5.0, 5.0))
        val world = Scenario("climb", Size(60.0, 60.0), Vec2(30.0, 29.0 + from), cover = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, bags, id = 1)), foes = listOf(foe)).world(seed = 7)
        private var climbed = 0
        val take = film(world, press + 40, 4) { tick ->
            (world.soldier.action as? Action.Climb)?.let { climbed++; world.during(it) }
            way.copy(climb = tick == press, holdFire = true)
        }.also { assertTrue(climbed > 5, "He did climb $name") }
        val measure = Measure(take.figures, take.dt) { x, z -> if (Vec2(x, z) in bags) 1.0 else 0.0 }

        /** The bags are no ground for his hips. */
        val hips = Measure(take.figures, take.dt)
        override fun toString() = name
    }

    private val still = Input()
    private val north = stick(Gait.WALK, Vec2(0.0, -1.0))
    private val climbs by lazy {
        listOf(0.36, 0.5, 0.65, 0.79).map { Climb("from $it m", it, 5, still) } +
            (0..5).map { Climb("on the walk, $it", 1.6, 14 + it, north) } +
            Climb("crouched", 0.5, 25, still.copy(stance = Stance.CROUCH))
    }

    private val upright get() = climbs.filter { "$it" != "crouched" }

    private fun hold(limit: Double, climbs: List<Climb> = this.climbs, of: (Climb) -> Double) {
        val broken = climbs.map { it to of(it) }.filter { it.second > limit }.sortedByDescending { it.second }
        assertTrue(broken.isEmpty(), "Over $limit: $broken")
    }

    @Test fun `he climbs over low cover with a boot on top of it, and that boot does not slide`() {
        for (climb in climbs) {
            val top = climb.take.contacts.filter { Vec2(it.at.x, it.at.z) in bags }
            assertEquals(1, top.size, "$climb: ${climb.take.contacts}")
        }
        hold(1.0, upright) { it.measure.slide().value }
        hold(6.0) { it.measure.hover().value }
    }

    /** A walker can have a boot in the bags before he climbs. After a third of the climb both are out. */
    @Test fun `no boot goes through the cover that he climbs over`() = hold(100.0) { climb ->
        climb.take.ticks(climb.press + 7, climb.press + 40).figures.maxOf { man -> BOOTS.maxOf { if (Vec2(man[it].x, man[it].z) in bags) (1.0 - man[it].y) * 1000 else 0.0 } }
    }

    @Test fun `he goes up and comes down in one go, without a jump`() {
        hold(105.0) { it.hips.pelvisStep().value }
        hold(55.0, upright) { it.measure.speed(true, BOOTS).value }
        for (climb in climbs) assertTrue(climb.take.figures.maxOf { it[PELVIS].y } > 1.4, "$climb: his hips never get over it")
    }

    @Test fun `when the far side is taken he comes back down where he was`() {
        val climb = Climb("and back", 0.5, 5, still) { if (it.ticksLeft in 12..16) foe(5)!!.pos = it.way!!.to }
        assertTrue(climb.world.soldier.pos.y > 29.0, "He is back")
        assertTrue(climb.measure.slide().value < 1, "${climb.measure.slide()}")
        assertTrue(climb.hips.pelvisStep().value < 105, "${climb.hips.pelvisStep()}")
    }
}
