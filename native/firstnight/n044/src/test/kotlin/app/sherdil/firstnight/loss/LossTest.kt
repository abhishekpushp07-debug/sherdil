package app.sherdil.firstnight.loss

import app.sherdil.rules.Digest
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Part
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Size
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import app.sherdil.rules.shootAt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

private const val WEST = 1L
private const val NORTH = 2L
private const val HUT = 90L

/** Stands in for the signal hut until its phase is merged. */
private class FakePost(var hp: Double) : Part {
    override fun copy() = FakePost(hp)
    override fun digest(into: Digest) = into.add(hp)
}

private val World.fakePost get() = parts["fakePost"] as FakePost

/** Open ground with the soldier in the middle, one foe 20 m west and one 12 m north. */
private fun yard() = Scenario(
    id = "yard",
    size = Size(60.0, 60.0),
    soldier = Vec2(30.0, 30.0),
    foes = listOf(
        ScenarioFoe(WEST, FoeKind.BANDOOKCHI, Vec2(10.0, 30.0)),
        ScenarioFoe(NORTH, FoeKind.PEHREDAR, Vec2(30.0, 18.0)),
    ),
).world(seed = 7).also { it.parts["fakePost"] = FakePost(250.0) }

/** On tick 3 the given things happen. A burnt post loses the mission, as its own phase will decide. */
private fun rules(onTick3: (World) -> Unit) = Rules.BASE
    .with(Stage.DAMAGE) { if (it.tick == 3L) onTick3(it) }
    .with(Stage.OBJECTIVES) { if (it.fakePost.hp <= 0.0) it.status = Status.LOST }
    .withLossRecord { Post(HUT, "Signal hut", it.fakePost.hp) }

private fun Rules.play(world: World, ticks: Int = 10) = world.also {
    repeat(ticks) { step(world, Input(holdFire = true)) }
}

/** A round that cannot miss. */
private fun World.shootSoldier(by: Long, weapon: Weapon = Weapon.AK) = shootAt(this, foe(by)!!, weapon, soldier, chance = 1.0)

class LossTest {
    @Test
    fun `Loss · a fatal shot and a burnt hut leave different records on their own tick`() {
        val shot = rules { it.soldier.hp = 20.0; it.shootSoldier(WEST) }.play(yard())
        val burnt = rules { it.fakePost.hp = 0.0 }.play(yard())

        assertEquals(Loss(3, Cause.SoldierFell(at = Vec2(30.0, 30.0))), shot.loss)
        assertEquals(Loss(3, Cause.PostFell(Post(HUT, "Signal hut", hp = 0.0))), burnt.loss)
    }

    @Test
    fun `Loss · a wound and a damaged hut are not a loss`() {
        val world = rules { it.shootSoldier(WEST); it.fakePost.hp = 1.0 }.play(yard())
        assertEquals(Status.PLAYING, world.status)
        assertNull(world.loss)
    }

    @Test
    fun `Loss · the record travels with a copy and counts in the fingerprint`() {
        val world = rules { it.fakePost.hp = 0.0 }.play(yard())
        assertEquals(world.loss, world.copy().loss)
        assertEquals(world.fingerprint(), world.copy().fingerprint())
        assertNotEquals(world.fingerprint(), world.copy().also { it.parts -= "n044" }.fingerprint())
    }
}
