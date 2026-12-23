package app.sherdil.firstnight.loss

import app.sherdil.firstnight.ARMOURY
import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.Action
import app.sherdil.rules.Calibre
import app.sherdil.rules.Cause
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Digest
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Guard
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Part
import app.sherdil.rules.ReloadStage
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Slot
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.applyHit
import app.sherdil.rules.damageCover
import app.sherdil.rules.fingerprint
import app.sherdil.rules.forward
import app.sherdil.rules.guard
import app.sherdil.rules.plus
import app.sherdil.rules.revive
import app.sherdil.rules.shootAt
import app.sherdil.rules.times
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val WEST = 1L
private const val NORTH = 2L
private const val HUT = 90L

/** So little health that any round that reaches him is fatal, whatever the difficulty, the wall or the luck of a head hit. */
private const val LAST_POINT = 1.0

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
private fun rules(hutName: String = "Signal hut", onTick3: (World) -> Unit) = Rules.BASE
    .with(Stage.DAMAGE) { if (it.tick == 3L) onTick3(it) }
    .with(Stage.OBJECTIVES) { if (it.fakePost.hp <= 0.0) it.status = Status.LOST }
    .withLossRecord { Post(HUT, hutName, it.fakePost.hp, maxHp = 250.0) }

/** He holds the button that ducks behind whatever is in reach. In the open it does nothing. */
private fun Rules.play(world: World, ticks: Int = 10, duck: Boolean = true) = world.also {
    repeat(ticks) { step(world, Input(holdFire = true, aad = duck)) }
}

/** A round that cannot miss, unless the chance is 0. */
private fun World.shootSoldier(by: Long, weapon: Weapon = Weapon.AK, chance: Double = 1.0) =
    shootAt(this, foe(by)!!, weapon, soldier, chance)

private val WEST_HIT = FatalHit(WEST, FoeKind.BANDOOKCHI, Weapon.AK, Cause.BULLET, origin = Vec2(10.0, 30.0), distance = 20.0, seen = true)

private val BURNT_HUT = Post(HUT, "Signal hut", hp = 0.0, maxHp = 250.0)

private val World.fall get() = loss!!.primary as LossCause.SoldierFell
private val World.fatalHit get() = fall.hit

/** Sandbags just north of the soldier, who ducks behind them. */
private fun World.duckBehind(kind: CoverKind = CoverKind.SANDBAG_WALL, shape: Shape = Shape.Box(29.0, 29.05, 2.0, 0.6)) = also {
    addCover(kind, shape)
}

/** A reload of the gun in his hand with this many ticks to go. */
private fun Soldier.reload(ticksLeft: Int) = Action.Reload(gun!!.serial, ReloadStage.MID, ticksLeft)

/** Enough harm to kill him by the only way anyone loses health. */
private fun World.kill(cause: Cause, by: Long?, weapon: Weapon?, from: Vec2) =
    applyHit(this, Hit(soldier.id, damage = 500.0, cause, from, by, weapon))

class LossTest {
    @Test
    fun `Loss · a fatal shot and a burnt hut leave different records on their own tick`() {
        val shot = rules { it.soldier.hp = LAST_POINT; it.shootSoldier(WEST) }.play(yard())
        val burnt = rules { it.fakePost.hp = 0.0 }.play(yard())

        assertEquals(Loss(3, listOf(LossCause.SoldierFell(at = Vec2(30.0, 30.0), WEST_HIT, reason = null))), shot.loss)
        assertEquals(Loss(3, listOf(LossCause.PostFell(BURNT_HUT))), burnt.loss)
        assertEquals(listOf<Event>(Event.Lost(shot.death)), shot.events.filter { it is Event.Lost || it is PostLost })
        assertEquals(listOf<Event>(PostLost(BURNT_HUT)), burnt.events)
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

    @Test
    fun `Loss · turning the camera and moving the shooter later leave the report alone`() {
        val rules = rules { it.soldier.hp = LAST_POINT; it.shootSoldier(WEST) }
        var camera = 0.5
        val world = rules.play(yard(), ticks = 4)
        val report = world.lossReport(camera)!!

        camera = 2.0
        world.foe(WEST)!!.pos = Vec2(50.0, 50.0)
        world.foe(WEST)!!.heading = 3.0
        world.soldier.pos = Vec2(5.0, 5.0)
        rules.play(world)

        assertEquals(0.5, report.viewHeading)
        assertEquals(LossCause.SoldierFell(Vec2(30.0, 30.0), WEST_HIT, reason = null), report.loss.primary)
        assertEquals(report.loss, world.loss)
    }

    @Test
    fun `Loss · a run that goes on has no report`() = assertNull(rules {}.play(yard()).lossReport(0.0))

    @Test
    fun `Loss · of two rounds on one tick the one that killed him names the shooter`() {
        // At full health even a hit to the head leaves him standing, so the second round is always the fatal one.
        val northFirst = rules {
            it.shootSoldier(NORTH, Weapon.PISTOL)
            it.soldier.hp = LAST_POINT
            it.shootSoldier(WEST)
        }
        assertEquals(WEST_HIT, northFirst.play(yard()).fatalHit)

        val westFirst = rules {
            it.shootSoldier(WEST)
            it.soldier.hp = LAST_POINT
            it.shootSoldier(NORTH, Weapon.PISTOL)
        }
        val north = FatalHit(NORTH, FoeKind.PEHREDAR, Weapon.PISTOL, Cause.BULLET, origin = Vec2(30.0, 18.0), distance = 12.0, seen = true)
        assertEquals(north, westFirst.play(yard()).fatalHit)
    }

    @Test
    fun `Loss · a round into a man who has already fallen is not the cause`() {
        val world = rules {
            it.soldier.hp = LAST_POINT
            it.shootSoldier(WEST)
            it.shootSoldier(NORTH)
        }.play(yard())
        assertEquals(2, world.events.count { it is Event.Shot && it.target == world.soldier.id })
        assertEquals(WEST_HIT, world.fatalHit)
    }

    @Test
    fun `Loss · the origin comes from the fatal round when one shooter fires twice`() {
        val world = rules {
            it.foe(WEST)!!.pos = Vec2(14.0, 30.0)
            it.shootSoldier(WEST)
            it.soldier.hp = LAST_POINT
            it.foe(WEST)!!.pos = Vec2(10.0, 30.0)
            it.shootSoldier(WEST)
            it.foe(WEST)!!.pos = Vec2(6.0, 30.0)
            it.shootSoldier(WEST)
        }.play(yard())
        assertEquals(WEST_HIT, world.fatalHit)
    }

    @Test
    fun `Loss · an end without a kill claims no attacker`() {
        val unknown = rules {
            it.shootSoldier(WEST)
            it.soldier.hp = 0.0
        }.play(yard())
        assertNull(unknown.fatalHit)
    }

    @Test
    fun `Loss · a round that misses after he falls is not the cause`() {
        val world = rules {
            it.soldier.hp = LAST_POINT
            it.shootSoldier(WEST)
            it.shootSoldier(NORTH, chance = 0.0)
        }.play(yard())
        assertEquals(WEST_HIT, world.fatalHit)
    }

    @Test
    fun `Loss · a man who shot and missed is not blamed for a death without a shot`() {
        val world = rules {
            it.shootSoldier(NORTH, chance = 0.0)
            it.soldier.hp = 0.0
        }.play(yard())
        assertEquals(Loss(3, listOf(LossCause.SoldierFell(Vec2(30.0, 30.0), hit = null, reason = null))), world.loss)
    }

    @Test
    fun `Loss · a grenade is measured from its blast even when its thrower also fired`() {
        val world = rules {
            it.shootSoldier(WEST, chance = 0.0)
            it.kill(Cause.BLAST, by = WEST, weapon = null, from = Vec2(33.0, 34.0))
        }.play(yard())
        val hit = FatalHit(WEST, FoeKind.BANDOOKCHI, null, Cause.BLAST, origin = Vec2(33.0, 34.0), distance = 5.0, seen = true)
        assertEquals(hit, world.fatalHit)
        assertEquals(Shooter(FoeKind.BANDOOKCHI, distance = null, bearing = null), world.lossReport(0.0)!!.shooter)
    }

    @Test
    fun `Loss · a man revived on the tick he was killed plays on`() {
        val world = rules { it.soldier.hp = LAST_POINT; it.shootSoldier(WEST) }
            .with(Stage.ITEMS) { if (it.tick == 3L) revive(it, 40.0) }
            .play(yard())
        assertEquals(Status.PLAYING, world.status)
        assertNull(world.loss)
    }

    @Test
    fun `Loss · a run lost for another reason has no record`() {
        val world = rules { it.status = Status.LOST }.play(yard())
        assertEquals(Status.LOST, world.status)
        assertNull(world.loss)
    }

    @Test
    fun `Loss · the language of the hut's name leaves the fingerprint alone`() {
        fun burn(name: String) = rules(name) { it.fakePost.hp = 0.0 }.play(yard())
        assertNotEquals(burn("Signal hut").loss, burn("सिग्नल झोपड़ी").loss)
        assertEquals(burn("Signal hut").fingerprint(), burn("सिग्नल झोपड़ी").fingerprint())
    }

    @Test
    fun `Loss · when he falls and the hut burns together both are kept and his fall comes first`() {
        val both = listOf(LossCause.SoldierFell(Vec2(30.0, 30.0), WEST_HIT, reason = null), LossCause.PostFell(BURNT_HUT))
        val hutFirst = rules { it.fakePost.hp = 0.0; it.soldier.hp = LAST_POINT; it.shootSoldier(WEST) }
        val soldierFirst = rules { it.soldier.hp = LAST_POINT; it.shootSoldier(WEST); it.fakePost.hp = 0.0 }

        for (rules in listOf(hutFirst, soldierFirst)) {
            val world = rules.play(yard())
            assertEquals(Loss(3, both), world.loss)
            assertEquals(both[0], world.loss!!.primary)
            assertEquals(PostLost(BURNT_HUT), world.events.single { it is PostLost })

            val replay = rules.play(rules.play(yard(), ticks = 2).copy())
            assertEquals(world.loss, replay.loss)
            assertEquals(world.fingerprint(), replay.fingerprint())
        }
    }

    @Test
    fun `Loss · a hut that burned first ends the run before a later shot can count`() {
        val world = rules { it.fakePost.hp = 0.0; it.soldier.hp = LAST_POINT }
            .with(Stage.AI) { if (it.tick == 4L) it.shootSoldier(WEST) }
            .play(yard())
        assertEquals(Loss(3, listOf(LossCause.PostFell(BURNT_HUT))), world.loss)
    }

    @Test
    fun `Loss · after a right turn a western hit points behind and to the left`() {
        val world = rules { it.soldier.hp = LAST_POINT; it.shootSoldier(WEST) }.play(yard())
        fun bearing(degrees: Double) = world.lossReport(degrees * PI / 180)!!.shooter!!.bearing!! * 180 / PI

        assertEquals(-90.0, bearing(0.0), 1e-9)
        assertEquals(-135.0, bearing(45.0), 1e-9)
        assertEquals(0.0, bearing(-90.0), 1e-9)
        assertEquals(90.0, bearing(180.0), 1e-9)
        assertEquals(-135.0, bearing(45.0 + 3 * 360), 1e-9)
    }

    @Test
    fun `Loss · the arrow points where the last camera would draw the shooter`() {
        val world = rules { it.soldier.hp = LAST_POINT; it.shootSoldier(WEST) }.play(yard())
        val toShooter = Vec2(-1.0, 0.0)
        for (heading in listOf(0.3, 2.0, -2.5)) {
            val bearing = world.lossReport(heading)!!.shooter!!.bearing!!
            val ahead = Vec2(sin(heading), -cos(heading))
            val right = Vec2(cos(heading), sin(heading))
            assertEquals(toShooter.x * ahead.x + toShooter.y * ahead.y, cos(bearing), 1e-9)
            assertEquals(toShooter.x * right.x + toShooter.y * right.y, sin(bearing), 1e-9)
        }
    }

    @Test
    fun `Loss · there is no bearing without a direction to give`() {
        val shot = rules { it.soldier.hp = LAST_POINT; it.shootSoldier(WEST) }.play(yard())
        assertNull(shot.lossReport(Double.NaN)!!.shooter!!.bearing)
        assertNull(shot.lossReport(Double.POSITIVE_INFINITY)!!.shooter!!.bearing)

        val touching = rules { it.soldier.hp = LAST_POINT; it.foe(WEST)!!.pos = it.soldier.pos; it.shootSoldier(WEST) }.play(yard())
        assertNull(touching.lossReport(0.0)!!.shooter!!.bearing)
        assertNull(rules { it.soldier.hp = 0.0 }.play(yard()).lossReport(0.0)!!.shooter)
        assertNull(rules { it.fakePost.hp = 0.0 }.play(yard()).lossReport(0.0)!!.shooter)
    }

    @Test
    fun `Loss · a hit from the side while ducked names the exposed side and the front stops the same round`() {
        val side = rules { it.soldier.hp = LAST_POINT; it.shootSoldier(WEST) }.play(yard().duckBehind())
        assertEquals(Reason.EXPOSED_SIDE, side.fall.reason)

        val front = rules { it.soldier.hp = LAST_POINT; it.shootSoldier(NORTH) }.play(yard().duckBehind())
        assertEquals(LAST_POINT, front.soldier.hp)
        assertNull(front.loss)
    }

    @Test
    fun `Loss · the protected side ends 60 degrees from the nearest face of the cover`() {
        fun reasonAt(degrees: Double, wallFrom: Double): Reason? {
            val from = Vec2(30.0, 30.0) + forward(degrees * PI / 180) * 15.0
            val world = yard().duckBehind(shape = Shape.Box(wallFrom, 29.05, 10.0, 0.6))
            return rules {
                it.foe(WEST)!!.pos = from
                it.kill(Cause.BULLET, WEST, Weapon.AK, from)
            }.play(world).fall.reason
        }
        // He ducks at one end of a long wall, so its middle lies far to one side of him.
        val atWestEnd = 29.8
        val atEastEnd = 20.2
        assertNull(reasonAt(-59.0, atWestEnd))
        assertEquals(Reason.EXPOSED_SIDE, reasonAt(-61.0, atWestEnd))
        assertNull(reasonAt(59.0, atEastEnd))
        assertEquals(Reason.EXPOSED_SIDE, reasonAt(61.0, atEastEnd))
        assertNull(reasonAt(61.0, atWestEnd), "That round came through his own wall")
    }

    @Test
    fun `Loss · a shot past his cover, from the side or from behind, is told in words that are true for both`() {
        for (degrees in listOf(75, 90, 135, 180, 270)) {
            // The sandbags are north of him, so the angle is also the one from the middle of his cover.
            val from = Vec2(30.0, 30.0) + forward(degrees * PI / 180) * 10.0
            val world = rules { it.soldier.hp = LAST_POINT; it.foe(WEST)!!.pos = from; it.shootSoldier(WEST) }.play(yard().duckBehind())
            val report = world.lossReport(0.0)!!
            assertEquals(Reason.EXPOSED_SIDE, report.loss.let { (it.primary as LossCause.SoldierFell).reason }, "$degrees")
            assertEquals("Shot past your cover: move.", report.copy(loss = report.loss.seen()).text(Language.ENGLISH).advice, "$degrees")
        }
    }

    /** He may not have noticed a man behind him, and then the screen says nothing. Here the words matter. */
    private fun Loss.seen() = copy(causes = causes.map { (it as LossCause.SoldierFell).copy(hit = it.hit!!.copy(seen = true)) })

    @Test
    fun `Loss · no side was exposed when he stood, had no cover, or a second piece faced the shot`() {
        val shot = rules { it.soldier.hp = LAST_POINT; it.shootSoldier(WEST) }
        assertNull(shot.play(yard().duckBehind(), duck = false).fall.reason)
        assertNull(shot.play(yard().also { it.soldier.stance = Stance.CROUCH }).fall.reason)
        assertNull(shot.play(yard().duckBehind(shape = Shape.Box(29.0, 28.5, 2.0, 0.6))).fall.reason)

        val fence = Shape.Box(29.0, 29.0, 0.6, 2.0)
        val throughWood = rules { it.soldier.hp = LAST_POINT; it.shootSoldier(WEST) }
        assertNull(throughWood.play(yard().duckBehind().also { it.addCover(CoverKind.FENCE, fence) }).fall.reason)
    }

    @Test
    fun `Loss · cover counts as it stood when the round landed`() {
        val shape = Shape.Box(29.0, 28.65, 2.0, 1.0)
        fun World.breakCrate() = damageCover(this, cover.single().id, 500.0)
        val brokenAfter = rules { it.soldier.hp = LAST_POINT; it.shootSoldier(WEST); it.breakCrate() }
        assertEquals(Reason.EXPOSED_SIDE, brokenAfter.play(yard().duckBehind(CoverKind.CRATE, shape)).fall.reason)

        val brokenBefore = rules { it.breakCrate(); it.soldier.hp = LAST_POINT; it.shootSoldier(WEST) }
        assertNull(brokenBefore.play(yard().duckBehind(CoverKind.CRATE, shape)).fall.reason)
    }

    @Test
    fun `Loss · a blast comes before an exposed side, and a fall or a blade has no reason`() {
        fun reason(cause: Cause, by: Long?) = rules { it.kill(cause, by, weapon = null, from = Vec2(10.0, 30.0)) }
            .with(Stage.INPUT) { it.soldier.action = it.soldier.reload(40) }
        assertEquals(Reason.BLAST, reason(Cause.BLAST, WEST).play(yard().duckBehind()).fall.reason)
        assertEquals(Reason.EXPOSED_SIDE, reason(Cause.BULLET, WEST).play(yard().duckBehind()).fall.reason)
        assertNull(reason(Cause.BLADE, WEST).play(yard().duckBehind()).fall.reason)
        assertNull(reason(Cause.BLADE, WEST).play(yard()).fall.reason)
        assertNull(reason(Cause.FALL, null).play(yard()).fall.reason)
    }

    @Test
    fun `Loss · a round past the edge of a small rock is no fault of his`() {
        val rock = Shape.Circle(30.0, 29.05, 0.6)
        fun reasonFrom(degrees: Double) = rules {
            it.foe(WEST)!!.pos = it.soldier.pos + forward(degrees * PI / 180) * 15.0
            it.soldier.hp = LAST_POINT
            it.shootSoldier(WEST)
        }.play(yard().duckBehind(CoverKind.ROCK, rock)).fall.reason

        assertNull(reasonFrom(50.0))
        assertEquals(Reason.EXPOSED_SIDE, reasonFrom(70.0))
    }

    /** He is hit in the open in the given stage of tick 3, with this many ticks of a reload left before that tick. */
    private fun reasonWhileReloading(ticksLeft: Int?, stage: Stage, input: Input = Input(), weapon: Weapon = Weapon.INSAS): Reason? {
        val world = yard()
        world.soldier[Slot.LONG0] = world.newGun(weapon, rounds = 1)
        world.soldier.ammo.add(Calibre.BORE12, 10)
        val rules = rules {}
            .with(Stage.INPUT) { if (it.tick == 3L) it.soldier.action = ticksLeft?.let { left -> it.soldier.reload(left) } }
            .with(stage) { if (it.tick == 3L) { it.soldier.hp = LAST_POINT; it.shootSoldier(WEST) } }
        // The buttons are pressed on the fatal tick itself, because a held one counts only when it goes down.
        repeat(4) { rules.step(world, (if (it == 3) input else Input()).copy(holdFire = true)) }
        return world.fall.reason
    }

    @Test
    fun `Loss · reloading in the open is the reason only while the reload is still going`() {
        assertEquals(Reason.RELOADING_IN_THE_OPEN, reasonWhileReloading(40, Stage.AI))
        assertEquals(Reason.RELOADING_IN_THE_OPEN, reasonWhileReloading(40, Stage.DAMAGE))
        assertNull(reasonWhileReloading(null, Stage.AI))
        assertNull(reasonWhileReloading(1, Stage.DAMAGE), "The reload ended before the round landed")
    }

    @Test
    fun `Loss · a reload that was in his hands when the round landed still counts at the end of the tick`() {
        val swap = Input(swap = Slot.SIDE)
        assertEquals(Reason.RELOADING_IN_THE_OPEN, reasonWhileReloading(1, Stage.AI))
        assertEquals(Reason.RELOADING_IN_THE_OPEN, reasonWhileReloading(40, Stage.AI, swap))
        assertNull(reasonWhileReloading(40, Stage.DAMAGE, swap), "He gave the reload up before the round landed")
        assertEquals(Reason.RELOADING_IN_THE_OPEN, reasonWhileReloading(1, Stage.AI, weapon = Weapon.SHOTGUN))
    }

    @Test
    fun `Loss · a reload beside cover was not in the open`() {
        val world = yard().duckBehind()
        world.soldier.action = world.soldier.reload(60)
        assertNull(rules { it.soldier.hp = LAST_POINT; it.shootSoldier(WEST) }.play(world, duck = false).fall.reason)
    }

    /** Plays until the west man shoots him dead on this tick. */
    private fun shotOn(tick: Long, world: World, input: Input = Input()): World {
        val rules = rules {}.with(Stage.AI) { if (it.tick == tick) { it.soldier.hp = LAST_POINT; it.shootSoldier(WEST) } }
        while (world.status == Status.PLAYING && world.tick <= tick) rules.step(world, input.copy(holdFire = true))
        return world
    }

    private val sandbags = Shape.Box(29.0, 29.05, 2.0, 0.6)

    @Test
    fun `Loss · a long crossing between two covers is open ground`() {
        // He leaves the sandbags and runs east towards a second wall 25 m away.
        fun crossing() = yard().also {
            it.addCover(CoverKind.SANDBAG_WALL, sandbags)
            it.addCover(CoverKind.SANDBAG_WALL, Shape.Box(55.0, 28.0, 0.6, 4.0))
        }
        val run = Input(mx = 1.0)
        assertEquals(Reason.OPEN_GROUND, shotOn(140, crossing(), run).fall.reason)
        assertNull(shotOn(60, crossing(), run).fall.reason, "He had only just left cover")
        assertNull(shotOn(200, crossing(), run).fall.reason, "He had reached the second wall")
    }

    @Test
    fun `Loss · three seconds in the open are allowed and the next tick is not`() {
        assertNull(shotOn(89, yard()).fall.reason)
        assertEquals(Reason.OPEN_GROUND, shotOn(90, yard()).fall.reason)
    }

    @Test
    fun `Loss · the time in the open survives a copy and counts in the fingerprint`() {
        val world = yard()
        val rules = rules {}
        repeat(80) { rules.step(world, Input(holdFire = true)) }
        assertEquals(Reason.OPEN_GROUND, shotOn(90, world.copy()).fall.reason)

        val early = yard().also { rules.step(it, Input()) }
        assertNotEquals(world.fingerprint(), world.copy().also { it.parts["n044"] = early.parts["n044"]!! }.fingerprint())
    }

    @Test
    fun `Loss · a reload comes before open ground`() {
        val world = yard()
        world.soldier[Slot.LONG0] = world.newGun(Weapon.LMG, rounds = 1)
        world.soldier.ammo.add(Calibre.MM762, 100)
        assertEquals(Reason.RELOADING_IN_THE_OPEN, shotOn(100, world, Input(reload = true)).fall.reason)
    }

    @Test
    fun `Loss · a man he could see is named with his distance and bearing`() {
        val report = rules { it.soldier.hp = LAST_POINT; it.shootSoldier(WEST) }.play(yard()).lossReport(0.0)!!
        assertEquals(Cause.BULLET, report.cause)
        assertEquals(Shooter(FoeKind.BANDOOKCHI, distance = 20.0, bearing = -PI / 2), report.shooter)
    }

    @Test
    fun `Loss · a hidden man stays hidden and only the kind of damage is told`() {
        // His round comes through the thin wall, and he steps into the open afterwards.
        val world = yard().also { it.addCover(CoverKind.HUT_WALL, Shape.Box(20.0, 25.0, 0.3, 10.0)) }
        rules {
            it.soldier.hp = LAST_POINT
            it.shootSoldier(WEST)
            it.foe(WEST)!!.pos = Vec2(28.0, 30.0)
            it.visible += WEST
        }.play(world)
        val report = world.lossReport(0.0)!!
        assertEquals(Cause.BULLET, report.cause)
        assertNull(report.shooter)
        assertEquals(WEST_HIT.copy(seen = false), world.fatalHit)
    }

    @Test
    fun `Loss · a man who dies or leaves on the same tick is still the one he saw`() {
        val fallen = rules {
            it.foe(WEST)!!.hp = 1.0
            it.soldier.hp = LAST_POINT
            shootAt(it, it.soldier, Weapon.INSAS, it.foe(WEST)!!, chance = 1.0)
            it.shootSoldier(WEST)
        }.play(yard())
        assertEquals(WEST_HIT, fallen.fatalHit)

        val gone = rules { it.soldier.hp = LAST_POINT; it.shootSoldier(WEST); it.foes.clear() }.play(yard())
        assertEquals(WEST_HIT, gone.fatalHit)
        assertEquals(FoeKind.BANDOOKCHI, gone.lossReport(0.0)!!.shooter!!.kind)
    }

    @Test
    fun `Loss · a fall names nobody, and a burnt hut or an unknown end has no cause to tell`() {
        val world = rules { it.kill(Cause.FALL, by = null, weapon = null, from = it.soldier.pos) }.play(yard())
        val hit = FatalHit(actor = null, kind = null, weapon = null, Cause.FALL, origin = Vec2(30.0, 30.0), distance = 0.0, seen = false)
        assertEquals(hit, world.fatalHit)
        val fall = world.lossReport(0.0)!!
        assertEquals(Cause.FALL, fall.cause)
        assertNull(fall.shooter)

        for (end in listOf(rules { it.soldier.hp = 0.0 }, rules { it.fakePost.hp = 0.0 })) {
            val unknown = end.play(yard()).lossReport(0.0)!!
            assertNull(unknown.cause)
            assertNull(unknown.shooter)
        }
    }

    @Test
    fun `Loss · a kill he was revived from does not explain how he fell later on the same tick`() {
        val healed = rules { it.soldier.hp = LAST_POINT; it.shootSoldier(WEST) }
            .with(Stage.ITEMS) { if (it.tick == 3L) revive(it, LAST_POINT) }

        val noShot = healed.with(Stage.OBJECTIVES) { if (it.tick == 3L) it.soldier.hp = 0.0 }.play(yard())
        assertNull(noShot.fatalHit)

        val second = healed.with(Stage.OBJECTIVES) { if (it.tick == 3L) it.shootSoldier(NORTH) }.play(yard())
        assertEquals(NORTH, second.fatalHit!!.actor)
    }

    @Test
    fun `Loss · a kill on an earlier tick does not explain a later fall`() {
        val world = rules { it.soldier.hp = LAST_POINT; it.shootSoldier(WEST) }
            .with(Stage.ITEMS) { if (it.tick == 3L) revive(it, LAST_POINT) }
            .with(Stage.AI) { if (it.tick == 5L) it.soldier.hp = 0.0 }
            .play(yard())
        assertEquals(Loss(5, listOf(LossCause.SoldierFell(Vec2(30.0, 30.0), hit = null, reason = null))), world.loss)
    }

    @Test
    fun `Loss · a round through a wall never blames open ground or a reload`() {
        val hut = listOf(
            Shape.Box(27.5, 27.5, 0.2, 5.0), Shape.Box(32.3, 27.5, 0.2, 5.0),
            Shape.Box(27.5, 27.5, 5.0, 0.2), Shape.Box(27.5, 32.3, 5.0, 0.2),
        )
        val wall = listOf(Shape.Box(28.3, 25.0, 0.2, 10.0))
        for (walls in listOf(hut, wall)) {
            fun world() = yard().also { world -> walls.forEach { world.addCover(CoverKind.HUT_WALL, it) } }
            fun shot(tick: Long, reloading: Boolean) = rules {}
                .with(Stage.INPUT) { if (reloading) it.soldier.action = it.soldier.reload(40) }
                .with(Stage.AI) { if (it.tick == tick) { it.soldier.hp = LAST_POINT; it.shootSoldier(WEST) } }
                .play(world(), ticks = tick.toInt() + 1)
            assertNull(shot(100, reloading = false).fall.reason)
            assertNull(shot(100, reloading = true).fall.reason)
        }
    }

    @Test
    fun `Loss · a wall that broke before the round no longer shelters, and one that broke after did`() {
        fun reason(breakFirst: Boolean): Reason? {
            val world = yard()
            val wall = world.addCover(CoverKind.HUT_WALL, Shape.Box(28.3, 25.0, 0.2, 10.0))
            // A reload, because beside a wall the time in the open has not begun yet.
            world.soldier.action = world.soldier.reload(200)
            return rules {}.with(Stage.AI) {
                if (it.tick == 100L) {
                    if (breakFirst) damageCover(it, wall, 500.0)
                    it.soldier.hp = LAST_POINT
                    it.shootSoldier(WEST)
                    damageCover(it, wall, 500.0)
                }
            }.play(world, ticks = 101).fall.reason
        }
        assertEquals(Reason.RELOADING_IN_THE_OPEN, reason(breakFirst = true))
        assertNull(reason(breakFirst = false))
    }

    @Test
    fun `Loss · a khukri after a long time in the open has no reason`() {
        val world = rules {}
            .with(Stage.AI) { if (it.tick == 100L) it.kill(Cause.BLADE, WEST, Weapon.KHUKRI, from = Vec2(29.0, 30.0)) }
            .play(yard(), ticks = 101)
        assertEquals(Cause.BLADE, world.fatalHit!!.cause)
        assertNull(world.fall.reason)
    }

    @Test
    fun `Loss · the screen does not hear that a hidden man shot past the cover`() {
        fun report(hidden: Boolean): LossReport {
            val rules = Rules.BASE
                .with(Stage.SENSES) { if (hidden) it.visible.clear() }
                .with(Stage.DAMAGE) { if (it.tick == 3L) { it.soldier.hp = LAST_POINT; it.shootSoldier(WEST) } }
                .withLossRecord { null }
            val world = rules.play(yard().duckBehind())
            assertEquals(Reason.EXPOSED_SIDE, world.fall.reason)
            return world.lossReport(0.0)!!
        }
        assertEquals(Reason.EXPOSED_SIDE, report(hidden = false).reason)
        assertNull(report(hidden = true).reason)
    }

    @Test
    fun `Loss · the bearing is measured from where he was hit, even if his body is moved later that tick`() {
        val world = rules { it.soldier.hp = LAST_POINT; it.shootSoldier(WEST) }
            .with(Stage.ITEMS) { if (it.tick == 3L) it.soldier.pos = Vec2(30.0, 40.0) }
            .play(yard())
        assertEquals(-PI / 2, world.lossReport(0.0)!!.shooter!!.bearing!!, 1e-9)
    }

    @Test
    fun `Loss · sandbags in front of the rifleman do not shelter a man in the open`() {
        for (x in listOf(10.8, 19.8)) for (reloading in listOf(false, true)) {
            val world = yard().also { it.addCover(CoverKind.SANDBAG_WALL, Shape.Box(x, 28.0, 0.4, 4.0)) }
            val reason = rules {}
                .with(Stage.INPUT) { if (reloading) it.soldier.action = it.soldier.reload(40) }
                .with(Stage.AI) { if (it.tick == 100L) { it.soldier.hp = LAST_POINT; it.shootSoldier(WEST) } }
                .play(world, ticks = 101).fall.reason
            assertEquals(if (reloading) Reason.RELOADING_IN_THE_OPEN else Reason.OPEN_GROUND, reason, "Sandbags at $x")
        }
    }

    @Test
    fun `Loss · sandbags a metre from him still shelter`() {
        val world = yard().also { it.addCover(CoverKind.SANDBAG_WALL, Shape.Box(28.6, 28.0, 0.4, 4.0)) }
        val reason = rules {}.with(Stage.AI) { if (it.tick == 100L) it.kill(Cause.BULLET, WEST, Weapon.AK, it.foe(WEST)!!.pos) }
            .play(world, ticks = 101).fall.reason
        assertNull(reason)
    }

    @Test
    fun `Loss · the reason belongs to the place he was hit, even if his body is moved later that tick`() {
        fun moved(world: World, to: Vec2) = rules {}
            .with(Stage.AI) { if (it.tick == 100L) { it.soldier.hp = LAST_POINT; it.shootSoldier(WEST) } }
            .with(Stage.ITEMS) { if (it.tick == 100L) it.soldier.pos = to }
            .play(world, ticks = 101).fall.reason
        val wall = Shape.Box(28.3, 25.0, 0.2, 10.0)
        assertNull(moved(yard().also { it.addCover(CoverKind.HUT_WALL, wall) }, to = Vec2(25.0, 30.0)))
        // From there the same shooter would be in front of the sandbags.
        assertEquals(Reason.EXPOSED_SIDE, moved(yard().duckBehind(), to = Vec2(10.0, 50.0)))
    }

    @Test
    fun `Loss · a shot into the body after a deadly fall does not make the shooter the cause`() {
        val world = rules { it.shootSoldier(WEST) }
            .with(Stage.MOVE) { if (it.tick == 3L) it.kill(Cause.FALL, by = null, weapon = null, from = it.soldier.pos) }
            .play(yard())
        assertEquals(1, world.events.count { it is Event.Shot && it.target == world.soldier.id })
        assertEquals(Cause.FALL, world.fatalHit!!.cause)
        assertNull(world.fatalHit!!.actor)
        assertNull(world.fatalHit!!.weapon)
    }

    @Test
    fun `Loss · a wall that the fatal round itself broke still stood between them`() {
        val world = yard()
        val wall = world.addCover(CoverKind.HUT_WALL, Shape.Box(28.3, 25.0, 0.2, 10.0))
        damageCover(world, wall, CoverKind.HUT_WALL.hp - 5.0)
        rules {}.with(Stage.AI) { if (it.tick == 100L) { it.soldier.hp = LAST_POINT; it.shootSoldier(WEST) } }.play(world, ticks = 101)
        assertTrue(Event.CoverBroken(wall) in world.events)
        assertNull(world.fall.reason)
    }

    @Test
    fun `Loss · sandbags he ducked behind and then walked away from expose no side`() {
        fun shotAfterWalking(ticks: Long): World {
            val world = yard().duckBehind()
            val rules = rules {}.with(Stage.AI) { if (it.tick == ticks) { it.soldier.hp = LAST_POINT; it.shootSoldier(WEST) } }
            // He keeps the button held and walks south, away from the sandbags.
            while (world.status == Status.PLAYING) rules.step(world, Input(holdFire = true, aad = true, my = if (world.tick == 0L) 0.0 else 1.0))
            return world
        }
        assertEquals(Reason.EXPOSED_SIDE, shotAfterWalking(3).fall.reason)
        val away = shotAfterWalking(60)
        assertTrue(away.soldier.pos.y > 32.0)
        assertNull(away.fall.reason)
    }

    @Test
    fun `Loss · a man who has risen to look over his cover exposes no side`() {
        val world = yard().duckBehind()
        val rules = rules {}.with(Stage.AI) { if (it.tick == 40L) { it.soldier.hp = LAST_POINT; it.shootSoldier(WEST) } }
        while (world.status == Status.PLAYING) rules.step(world, Input(holdFire = true, aad = world.tick < 5))
        assertEquals(Guard.PEEKING, world.soldier.guard)
        assertNull(world.fall.reason)
    }

    /** A room of 6 m with a doorway in the west wall, and the soldier in its middle. */
    private fun room() = yard().also { world ->
        for (wall in listOf(
            Shape.Box(27.0, 27.0, 0.3, 2.4), Shape.Box(27.0, 30.6, 0.3, 2.4), Shape.Box(33.0, 27.0, 0.3, 6.0),
            Shape.Box(27.0, 27.0, 6.3, 0.3), Shape.Box(27.0, 33.0, 6.3, 0.3),
        )) world.addCover(CoverKind.HUT_WALL, wall)
    }

    @Test
    fun `Loss · a man shot through the doorway of a hut was not in the open, not even with a reload`() {
        assertNull(shotOn(100, room()).fall.reason)
        assertNull(shotOn(100, room().also { it.soldier.action = it.soldier.reload(200) }).fall.reason)
    }

    @Test
    fun `Loss · in the middle of a wide hut a round through the wall still blames no open ground`() {
        for (reloading in listOf(false, true)) {
            val world = yard().also { it.addCover(CoverKind.HUT_WALL, Shape.Box(24.0, 25.0, 0.3, 10.0)) }
            if (reloading) world.soldier.action = world.soldier.reload(200)
            assertNull(shotOn(100, world).fall.reason)
        }
    }

    @Test
    fun `Loss · a man crouched a metre behind sandbags and shot from the side was not in the open`() {
        val world = yard().also {
            it.addCover(CoverKind.SANDBAG_WALL, Shape.Box(28.0, 28.4, 4.0, 0.6))
            it.soldier.stance = Stance.CROUCH
        }
        assertNull(shotOn(100, world).fall.reason)
    }

    @Test
    fun `Loss · cover four metres away is near him and a little farther is not, whichever way it lies`() {
        for (side in listOf(Vec2(0.0, 1.0), Vec2(1.0, 0.0), Vec2(-1.0, 0.0))) for (kind in listOf(CoverKind.SANDBAG_WALL, CoverKind.BOULDER)) {
            fun reason(gap: Double, reloading: Boolean): Reason? {
                val middle = Vec2(30.0, 30.0) + side * (gap + 0.5)
                val world = yard().also { it.addCover(kind, Shape.Circle(middle.x, middle.y, 0.5)) }
                if (reloading) world.soldier.action = world.soldier.reload(200)
                return shotOn(100, world).fall.reason
            }
            if (side.x < 0 && kind == CoverKind.BOULDER) continue // The boulder stops that round.
            for (reloading in listOf(false, true)) assertNull(reason(4.0, reloading), "$kind to $side")
            assertEquals(Reason.OPEN_GROUND, reason(4.1, reloading = false), "$kind to $side")
            assertEquals(Reason.RELOADING_IN_THE_OPEN, reason(4.1, reloading = true), "$kind to $side")
        }
    }

    /** A guard of the real night stands here and shoots him after more than three seconds at this place. */
    private fun nightShot(at: Vec2, guard: Vec2) = chowki7().start(seed = 7).let {
        it.soldier.pos = at
        it.foe(101)!!.pos = guard
        val rules = Rules.BASE.with(Stage.AI) { world ->
            if (world.tick == 100L) { world.soldier.hp = LAST_POINT; shootAt(world, world.foe(101)!!, Weapon.AK, world.soldier, chance = 1.0) }
        }.withLossRecord { null }
        while (it.status == Status.PLAYING) rules.step(it, Input(holdFire = true))
        it.fall.reason
    }

    @Test
    fun `Loss · at the marker in the armoury he is not in the open, and where the night begins he is`() {
        assertNull(nightShot(ARMOURY, guard = Vec2(61.0, 91.0)), "The guard shoots through the door")
        val start = chowki7().scenario.soldier
        assertEquals(Reason.OPEN_GROUND, nightShot(start, guard = start + Vec2(10.0, 0.0)))
    }

    @Test
    fun `Loss · adding the record twice is refused on the first tick`() {
        assertFailsWith<IllegalStateException> { rules {}.withLossRecord { null }.step(yard(), Input()) }
        // An attempt brings its own record.
        assertFailsWith<IllegalStateException> { Attempt(chowki7(), Rules.BASE.withLossRecord { null }, seed = 7).step(Input()) }
    }

    @Test
    fun `Loss · a round through his own long high wall did not come past his cover`() {
        fun reason(degrees: Int, kind: CoverKind): Reason? {
            // He ducks 0.8 m south of the wall.
            val world = yard().duckBehind(kind, Shape.Box(20.0, 28.9, 20.0, 0.3))
            val from = Vec2(30.0, 30.0) + forward(degrees * PI / 180) * 15.0
            return rules { it.foe(WEST)!!.pos = from; it.kill(Cause.BULLET, WEST, Weapon.AK, from) }.play(world).fall.reason
        }
        for (degrees in listOf(61, 70, 80)) for (side in listOf(1, -1)) assertNull(reason(degrees * side, CoverKind.HUT_WALL), "$degrees")
        for (degrees in listOf(95, 135, 180)) assertEquals(Reason.EXPOSED_SIDE, reason(degrees, CoverKind.HUT_WALL), "$degrees")
    }

    /** A yard with a wall behind him that stops nothing, so he is never in the open. */
    private fun walledYard() = yard().also { it.addCover(CoverKind.SANDBAG_WALL, Shape.Box(2.0, 33.0, 50.0, 0.6)) }

    /** Rounds from these men pass him on these ticks, and one of the west man kills him on tick 200. */
    private fun underFire(
        shots: Map<Long, Long> = (80L..<200L step 30).associateWith { WEST },
        world: World = walledYard(),
        input: (Long) -> Input = { Input() },
    ): Reason? {
        val rules = rules {}.with(Stage.AI) { now ->
            shots[now.tick]?.let { now.shootSoldier(it, chance = 0.0) }
            if (now.tick == 200L) { now.soldier.hp = LAST_POINT; now.shootSoldier(WEST) }
        }
        while (world.status == Status.PLAYING && world.tick <= 200) rules.step(world, input(world.tick).copy(holdFire = true))
        return world.fall.reason
    }

    @Test
    fun `Loss · a man who stays where the rounds land for three seconds stood under fire`() = assertEquals(Reason.STOOD_UNDER_FIRE, underFire())

    @Test
    fun `Loss · rounds must come for three seconds before he stood under fire`() {
        assertEquals(Reason.STOOD_UNDER_FIRE, underFire(mapOf(110L to WEST)))
        assertNull(underFire(mapOf(111L to WEST)))
        assertNull(underFire(emptyMap()))
        assertNull(underFire(mapOf(20L to WEST)), "That fire had long ended")
        assertEquals(Reason.STOOD_UNDER_FIRE, underFire(mapOf(20L to WEST, 110L to WEST)))
    }

    @Test
    fun `Loss · a man who moved more than a metre in the last three seconds did not stand under fire`() {
        assertNull(underFire { if (it in 130L..<160L) Input(mx = 1.0) else Input() })
        // He goes out and comes back to the same spot.
        assertNull(underFire { Input(mx = if (it in 130L..<150L) 1.0 else if (it in 150L..<170L) -1.0 else 0.0) })
        assertEquals(Reason.STOOD_UNDER_FIRE, underFire { if (it in 130L..<134L) Input(mx = 0.5) else Input() }, "Half a step")
        assertEquals(Reason.STOOD_UNDER_FIRE, underFire { if (it in 20L..<60L) Input(mx = 1.0) else Input() }, "He came to a stop long before")
    }

    @Test
    fun `Loss · a man who used his cover in the last three seconds did not just stand under fire`() {
        fun duckedUntil(tick: Long, thenLeaves: Boolean) = underFire(world = walledYard().duckBehind()) {
            Input(aad = it in 20L..<tick, my = if (thenLeaves && it in tick..<tick + 15) 0.3 else 0.0)
        }
        assertNull(duckedUntil(150, thenLeaves = true), "He left it only a moment ago, half a metre away")
        assertNull(duckedUntil(90, thenLeaves = false), "He still looks over it")
        assertEquals(Reason.STOOD_UNDER_FIRE, duckedUntil(80, thenLeaves = true))
    }

    @Test
    fun `Loss · fire from hidden men alone says nothing, and one man he saw is enough`() {
        fun hiddenWest() = walledYard().also { it.addCover(CoverKind.HUT_WALL, Shape.Box(20.0, 25.0, 0.3, 7.0)) }
        val fire = (80L..<200L step 30).associateWith { WEST }
        assertNull(underFire(fire, hiddenWest()))
        assertEquals(Reason.STOOD_UNDER_FIRE, underFire(fire + (140L to NORTH), hiddenWest()))
        assertNull(underFire(fire + (95L to NORTH), hiddenWest()), "The man he saw had stopped long before")
    }

    /**
     * He runs west until the fatal round, which comes at this distance from the west man, who walks towards him at this
     * speed in metres a tick. Nobody moves before the wait is over.
     */
    private fun runAt(
        world: World = walledYard(), until: Double = 4.8, walks: Double = 0.0, runs: Boolean = true, wait: Int = 90, shooter: Long = WEST,
        cause: Cause = Cause.BULLET, change: (World) -> Unit = {},
    ): Reason? {
        world.foe(WEST)?.pos = Vec2(3.0, 30.0)
        var over = false
        val rules = rules {}.with(Stage.AI) { now ->
            change(now)
            val west = now.foe(WEST) ?: return@with
            if (now.tick >= wait) west.pos += Vec2(walks, 0.0)
            if (!over && west.pos.x + until >= now.soldier.pos.x) {
                over = true
                now.kill(cause, shooter, Weapon.AK, now.foe(shooter)!!.pos)
            }
        }
        while (world.status == Status.PLAYING) {
            check(world.tick < 600) { "They never met" }
            rules.step(world, Input(mx = if (runs && world.tick >= wait) -1.0 else 0.0, sprint = true, holdFire = true))
        }
        return world.fall.reason
    }

    @Test
    fun `Loss · a man who runs up to an armed man he sees went too close`() {
        assertEquals(Reason.WENT_TOO_CLOSE, runAt())
        assertNull(runAt(until = 5.4), "Not that close yet")
        assertNull(runAt(cause = Cause.BLADE))
        val near = walledYard().also { it.soldier.pos = Vec2(14.0, 30.0) }
        assertNull(runAt(near, wait = 0), "The night was not three seconds old")
        assertEquals(Reason.WENT_TOO_CLOSE, runAt(walledYard().also { it.soldier.pos = Vec2(14.0, 30.0) }))
    }

    @Test
    fun `Loss · someone already near three seconds before means he did not go too close`() {
        // The north man keeps ten metres and a little less from where he was then, whoever he is.
        fun follow(metres: Double) = runAt { it.foe(NORTH)!!.pos = it.soldier.pos + Vec2(0.0, -metres) }
        assertNull(follow(9.9))
        assertEquals(Reason.WENT_TOO_CLOSE, follow(10.1))
        assertEquals(Reason.WENT_TOO_CLOSE, runAt { it.foe(NORTH)!!.let { man -> man.surrendered = true; man.pos = it.soldier.pos + Vec2(0.0, -6.0) } }, "He had given up")
    }

    @Test
    fun `Loss · a man who was rushed did not go too close`() {
        assertNull(runAt(walks = 0.15, runs = false))
        assertNull(runAt(walks = 0.4), "Both ran, the other one faster")
        assertEquals(Reason.WENT_TOO_CLOSE, runAt(walks = 0.05), "Both came nearer, he much faster")
    }

    @Test
    fun `Loss · he went too close only to the man who shot him, whom he saw and who was there before`() {
        assertNull(runAt(shooter = NORTH))
        assertNull(runAt(walledYard().also { it.addCover(CoverKind.HUT_WALL, Shape.Box(4.0, 25.0, 0.3, 7.0)) }), "Behind a wall")
        val late = walledYard()
        val man = late.foe(WEST)!!
        assertNull(runAt(late) { if (it.tick == 0L) it.foes -= man else if (it.soldier.pos.x < 11.0 && it.foe(WEST) == null) it.foes += man })
    }

    @Test
    fun `Loss · on the same tick the older reasons come before the two about closeness and standing still`() {
        assertEquals(Reason.OPEN_GROUND, underFire(world = yard()))
        assertEquals(Reason.OPEN_GROUND, runAt(yard()))
        val reloading = yard()
        reloading.soldier[Slot.LONG0] = reloading.newGun(Weapon.LMG, rounds = 1)
        reloading.soldier.ammo.add(Calibre.MM762, 100)
        assertEquals(Reason.RELOADING_IN_THE_OPEN, underFire(world = reloading) { Input(reload = it >= 100) })
    }

    @Test
    fun `Loss · the last three seconds survive a copy`() {
        fun fire(world: World): World {
            val rules = rules {}.with(Stage.AI) {
                if (it.tick == 50L) it.shootSoldier(WEST, chance = 0.0)
                if (it.tick == 140L) { it.soldier.hp = LAST_POINT; it.shootSoldier(WEST) }
            }
            var now = world
            while (now.status == Status.PLAYING && now.tick < 200) {
                if (now.tick % 20 == 0L) now = now.copy()
                rules.step(now, Input(holdFire = true))
            }
            return now
        }
        assertEquals(Reason.STOOD_UNDER_FIRE, fire(walledYard()).fall.reason)
    }

    @Test
    fun `Loss · where he stood and when the fire began count in the fingerprint`() {
        /** The fingerprint of one and the same world after five seconds, with the memory of another way to get there. */
        fun print(shots: List<Long>, input: (Long) -> Input = { Input() }): String {
            val rules = rules {}.with(Stage.AI) { if (it.tick in shots) it.shootSoldier(WEST, chance = 0.0) }
            val world = walledYard()
            repeat(150) { rules.step(world, input(world.tick).copy(holdFire = true)) }
            val plain = walledYard().also { repeat(150) { _ -> rules {}.step(it, Input(holdFire = true)) } }
            return plain.also { it.parts["n044"] = world.parts["n044"]!! }.fingerprint()
        }
        assertNotEquals(print(listOf(40, 100)), print(listOf(50, 100)))
        assertNotEquals(print(emptyList()), print(emptyList()) { Input(mx = if (it in 80L..<100L) 1.0 else 0.0) })
    }

    @Test
    fun `Loss · rounds at somebody else are no fire at him`() {
        val rules = rules {}.with(Stage.AI) {
            if (it.tick % 30 == 0L) shootAt(it, it.foe(WEST)!!, Weapon.AK, it.foe(NORTH)!!, chance = 0.0)
            if (it.tick == 200L) { it.soldier.hp = LAST_POINT; it.shootSoldier(WEST) }
        }
        val world = walledYard()
        while (world.status == Status.PLAYING && world.tick <= 200) rules.step(world, Input(holdFire = true))
        assertNull(world.fall.reason)
    }

    @Test
    fun `Loss · a man shot through the cover he ducks behind on that very tick did not just stand there`() {
        fun duckAtLast(duck: Boolean): Reason? {
            val rules = rules {}.with(Stage.AI) {
                if (it.tick == 100L) it.shootSoldier(NORTH, chance = 0.0)
                if (it.tick == 200L) it.kill(Cause.BULLET, NORTH, Weapon.AK, it.foe(NORTH)!!.pos)
                if (it.tick in 101L..<200L && it.tick % 30 == 0L) it.shootSoldier(NORTH, chance = 0.0)
            }
            val world = walledYard().duckBehind()
            while (world.status == Status.PLAYING && world.tick <= 200) rules.step(world, Input(holdFire = true, aad = duck && world.tick == 200L))
            return world.fall.reason
        }
        assertNull(duckAtLast(duck = true))
        assertEquals(Reason.STOOD_UNDER_FIRE, duckAtLast(duck = false))
    }
}
