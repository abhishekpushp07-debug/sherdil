package app.sherdil.ai.minds

import app.sherdil.ai.minds.scenarios.camp
import app.sherdil.ai.senses.SensesCodec
import app.sherdil.rules.Event
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.Size
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import app.sherdil.save.Capture
import app.sherdil.save.Place as SavedPlace
import app.sherdil.save.Reading
import app.sherdil.save.Records
import app.sherdil.save.assertPartIsSaved
import app.sherdil.save.saveAndOpen
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class MindsCodecTest {
    private val spots = List(4) { Vec2(3.5 + it, 7.25 - it) }

    /** A man of whom nothing is as it was at the start. */
    private fun mind(state: State, duty: Duty) = Mind().also {
        it.state = state
        it.pose = Pose.KNEEL
        it.taken = true
        it.pinned = true
        it.slowed = true
        it.busy = true
        it.out = true
        it.duty = duty
        it.route = spots.take(2)
        it.leg = 1
        it.facing = 0.5
        it.balked = true
        it.rise = 12
        it.point = 2
        it.setOff = spots[2]
        it.partner = 6
        it.covers = true
        it.entry = Vec2(4.5, 6.5)
        it.still = 8
        it.runs = true
        it.way = Vec2(1.5, -0.5)
        it.guard = 2.25
        it.look = -1.25
        it.looked = 13
        it.ticksLeft = 77
        it.there = true
        it.pending = Pending(Act.THROW, 6)
        it.progress = Progress(spots[0], spots[1], gained = 0.125, ticks = 4, around = spots[3], arrived = true)
        it.thoughtTick = 40
        it.noiseTick = 39
        it.newsTick = 37
        it.began = 0.625
        it.alarmTick = 38
    }

    private val states = listOf(
        State.Routine, State.Suspicious(spots[0], blur = 1.5), State.Alert(spots[1], spots.drop(1)), State.Combat(spots[2]), State.Lost(spots[3]),
    )
    private val duties = listOf(
        Duty.Stand, Duty.Patrol(listOf("gate", "well"), pause = 2.5), Duty.Post("gate", facing = 0.75), Duty.Fire("fire"), Duty.Sleep("bed"),
        Duty.Work("bench"), Duty.Chat("yard", with = 5),
    )

    @Test
    fun `Codec · everything in every mind is saved`() {
        val minds = Minds()
        for (index in duties.indices) minds.byFoe[index + 3L] = mind(states[index % states.size], duties[index])
        assertPartIsSaved(MindsCodec, minds)
    }

    @Test
    fun `Codec · what a man does not have stays empty, and a patrol without a pause keeps the pause of its kind`() {
        val yard = Scenario("yard", Size(40.0, 40.0), Vec2(30.0, 30.0))
        val world = yard.world(seed = 1).also { it.play(1, Rules.BASE) }
        val minds = Minds()
        minds.byFoe[3] = Mind()
        minds.byFoe[4] = Mind().also { it.duty = Duty.Patrol(listOf("gate")) }
        world.parts[Minds.KEY] = minds
        val opened = Records(rules = 1, { SavedPlace(yard) }, listOf(MindsCodec)).saveAndOpen(world)
        assertEquals(world.fingerprint(), opened.fingerprint())
    }

    private val real = Rules.BASE.withMinds()
    private val records = Records(rules = 1, { SavedPlace(camp()) }, listOf(MindsCodec, SensesCodec))

    /** One tick in which much goes wrong for the men. The same seed does the same to any world. */
    private fun storm(world: World, chance: Random): List<Event> {
        for (foe in world.foes) {
            val mind = world.mind(foe)
            if (chance.nextInt(60) == 0) mind.taken = true
            if (chance.nextInt(60) == 0) mind.pinned = true
            if (chance.nextInt(700) == 0) mind.out = !mind.out
            if (chance.nextInt(400) == 0) world.sense(foe).let { it.far = !it.far }
        }
        val at = Vec2(2 + 36 * chance.nextDouble(), 2 + 36 * chance.nextDouble())
        val sound = chance.nextInt(150)
        val teller = chance.nextInt(100)
        val way = chance.nextDouble() * 2 * PI
        val walks = world.tick / 90 % 3 != 0L
        val rules = real.with(Stage.NOISE) { if (sound < 3) it.events += Event.Noise(0, at, if (sound == 0) 60.0 else 9.0) }
            .with(Stage.AI) { if (teller < it.foes.size) startTell(it, it.foes[teller], Act.THROW, 0.5) }
        rules.step(world, Input(mx = if (walks) cos(way) else 0.0, my = if (walks) sin(way) - 0.4 else 0.0, holdFire = true))
        return world.events.toList().also { for (foe in world.foes) if (world.sense(foe).far) walkRoutine(world, foe, 1) }
    }

    @Test
    fun `Codec · saved in the middle of a storm, a camp plays on exactly alike`() {
        val seen = mutableSetOf<String>()
        for (seed in 1L..8L) {
            val chance = Random(seed)
            val world = camp().world(seed)
            repeat(200 + chance.nextInt(1000)) { storm(world, chance) }
            repeat(3) {
                val opened = records.saveAndOpen(world)
                assertEquals(world.fingerprint(), opened.fingerprint(), "Seed $seed")
                for (foe in world.foes) {
                    val mind = world.mind(foe)
                    seen += mind.state::class.simpleName!!
                    if (mind.pending != null) seen += "pending"
                    if (mind.partner != null) seen += "partner"
                    if (mind.rise > 0) seen += "rise"
                    if (world.sense(foe).far) seen += "far"
                }
                val next = chance.nextLong()
                val (one, other) = Random(next) to Random(next)
                repeat(900) { assertEquals(storm(world, one), storm(opened, other), "Seed $seed, $it ticks later") }
                assertEquals(world.fingerprint(), opened.fingerprint(), "Seed $seed, 30 s later")
            }
        }
        assertTrue(seen.containsAll(listOf("Routine", "Suspicious", "Alert", "pending", "partner", "rise", "far")), "The storm showed only $seen")
    }

    @Test
    fun `Codec · short, long and damaged bytes are refused`() {
        val world = camp().world(seed = 3)
        val chance = Random(3)
        repeat(500) { storm(world, chance) }
        val good = records.write(records.capture(world, 1, 1) as Capture)
        assertIs<Reading.Opened>(records.read(good))
        for (size in good.indices) assertIs<Reading.Damaged>(records.read(good.copyOf(size)), "$size bytes")
        assertIs<Reading.Damaged>(records.read(good + 0))
        repeat(1000) {
            val bad = good.copyOf()
            val at = chance.nextInt(bad.size)
            bad[at] = (bad[at].toInt() xor (1 shl chance.nextInt(8))).toByte()
            assertIs<Reading.Damaged>(records.read(bad), "Byte $at")
        }
    }
}
