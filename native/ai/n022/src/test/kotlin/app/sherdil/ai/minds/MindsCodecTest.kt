package app.sherdil.ai.minds

import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.fingerprint
import app.sherdil.save.Records
import app.sherdil.save.Place as SavedPlace
import app.sherdil.save.assertPartIsSaved
import app.sherdil.save.saveAndOpen
import kotlin.test.Test
import kotlin.test.assertEquals

class MindsCodecTest {
    private val spots = List(4) { Vec2(3.5 + it, 7.25 - it) }

    /** A man of whom nothing is as it was at the start. */
    private fun mind(state: State, duty: Duty) = Mind().also {
        it.state = state
        it.pose = Pose.KNEEL
        it.taken = true
        it.pinned = true
        it.slowed = true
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
}
