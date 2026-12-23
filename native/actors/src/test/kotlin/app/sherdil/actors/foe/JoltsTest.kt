package app.sherdil.actors.foe

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Socket
import app.sherdil.actors.rig.Solved
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.foot
import app.sherdil.actors.rig.solve
import app.sherdil.rules.Cause
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class JoltsTest {
    private val here = Vec2(30.0, 30.0)
    private val there = Vec2(30.0, 50.0)
    private val sides = mapOf("front" to there, "back" to Vec2(30.0, 10.0), "his left" to Vec2(50.0, 30.0), "his right" to Vec2(10.0, 30.0))

    private fun yard(kind: FoeKind = FoeKind.BANDOOKCHI) = World(
        seed = 5, size = Size(60.0, 60.0), soldier = Soldier(0, there, 100.0), nextId = 10,
        foes = listOf(Foe(1, kind, here, 100.0, Routine.Stand).also { it.heading = PI }),
    )

    private fun shot(weapon: Weapon) = Event.Shot(1, weapon, here, there, 0)
    private fun hit(from: Vec2, damage: Double = 34.0, head: Boolean = false) = Event.Hit(0, 1, here, damage, Cause.BULLET, from, Weapon.INSAS, null, head)

    /** Every half tick of a man, with what happens to him on some ticks. The first moment is the end of tick 1. */
    private fun play(
        world: World, ticks: Int, deed: Deed = Deed.AIM, weapon: Weapon = world.foe(1)!!.kind.weapon, seed: Long = 0, each: (Int) -> Unit = {}, events: (Int) -> List<Event>,
    ): List<FoeMoment> {
        val body = FoeBody(1, seed)
        return (1..ticks).flatMap { tick ->
            each(tick)
            Rules.EMPTY.with(Stage.FIRE) { it.events += events(tick) }.step(world, Input())
            body.observe(world, Doing(deed, 1, if (deed == Deed.AIM) 1 else null, Vec3(there.x, 1.6, there.y), weapon))
            listOf(body.sample(0.5)!!, body.sample(1.0)!!)
        }.drop(1)
    }

    private fun List<FoeMoment>.end(tick: Int) = this[(tick - 1) * 2]
    private fun FoeMoment.barrel() = gun!!.frame.turn * Vec3.FORWARD
    private fun degrees(a: Vec3, b: Vec3) = Math.toDegrees(acos((a.unit() dot b.unit()).coerceIn(-1.0, 1.0)))
    private fun FoeMoment.at(bone: Bone) = solve(pose, placement)[bone].at
    private fun FoeMoment.turn(bone: Bone) = solve(pose, placement)[bone].turn
    private fun FoeMoment.palms(): Double {
        val man = solve(pose, placement)
        val sockets = SOCKETS.getValue(gun!!.weapon)
        return maxOf((man[Socket.PALM_R].at - gun!!.frame * sockets.grip.at).length, (man[Socket.PALM_L].at - gun!!.frame * sockets.support!!.at).length) * 1000
    }

    @Test
    fun `Jolts · every round pushes him once, and in a burst each still leaves on the line`() {
        val pushes = mapOf(Weapon.AK to 3, Weapon.LMG to 3, Weapon.SMG to 2, Weapon.PISTOL to 6, Weapon.SNIPER to 50).mapValues { (weapon, pause) ->
            val still = play(yard(), 60, weapon = weapon) { emptyList() }
            val shots = List(if (pause > 20) 1 else 5) { 10 + it * pause }
            val fired = play(yard(), 60, weapon = weapon) { if (it in shots) listOf(shot(weapon)) else emptyList() }
            val line = still.end(10).barrel()
            for (tick in shots) assertTrue(degrees(fired.end(tick).barrel(), line) < 1.2, "$weapon at $tick: ${degrees(fired.end(tick).barrel(), line)}")
            assertTrue(degrees(fired.end(shots[0]).barrel(), line) < 0.01, "$weapon")
            assertTrue(degrees(fired.last().barrel(), line) < 0.01, "$weapon comes back")
            assertTrue(fired.drop(20).take(6).maxOf { it.barrel().y } > line.y + 0.008, "$weapon climbs")
            assertTrue(fired.all { it.palms() < 1.0 }, "$weapon stays in his hands")
            // He faces south, so a push goes north.
            fired.indices.maxOf { still[it].gun!!.frame.at.z - fired[it].gun!!.frame.at.z }
        }
        assertTrue(pushes.getValue(Weapon.AK) in 0.008..0.04, "$pushes")
        assertTrue(pushes.getValue(Weapon.LMG) > 1.3 * pushes.getValue(Weapon.AK) && pushes.getValue(Weapon.SNIPER) > 2 * pushes.getValue(Weapon.AK), "$pushes")
    }

    @Test
    fun `Jolts · a hit throws trunk and head away from where it came from, and his feet stay`() {
        for ((side, from) in sides) for (stance in listOf(Stance.STAND, Stance.CROUCH)) for (deed in listOf(Deed.WATCH, Deed.AIM, Deed.SURRENDER)) {
            val weapon = if (deed == Deed.SURRENDER) null else Weapon.AK
            fun run(events: (Int) -> List<Event>): List<FoeMoment> {
                val body = FoeBody(1)
                val world = yard()
                return (1..50).flatMap { tick ->
                    world.foe(1)!!.stance = stance
                    Rules.EMPTY.with(Stage.FIRE) { it.events += events(tick) }.step(world, Input())
                    body.observe(world, Doing(deed, 1, null, null, weapon))
                    listOf(body.sample(0.5)!!, body.sample(1.0)!!)
                }
            }
            val still = run { emptyList() }
            val struck = run { if (it == 20) listOf(hit(from)) else emptyList() }
            val away = Vec3(here.x - from.x, 0.0, here.y - from.y).unit()
            fun moved(bone: Bone, index: Int) = (struck[index].at(bone) - still[index].at(bone)) dot away
            val name = "$side, $stance, $deed"
            assertTrue((38..46).maxOf { moved(Bone.CHEST, it) } in 0.05..0.16, "$name: chest ${(38..46).map { moved(Bone.CHEST, it) }}")
            fun FoeMoment.eyes() = solve(pose, placement)[Socket.EYES].at
            assertTrue((38..46).maxOf { (struck[it].eyes() - still[it].eyes()) dot away } > 0.06, "$name: head ${(38..46).map { (struck[it].eyes() - still[it].eyes()) dot away }}")
            for (index in struck.indices) for (bone in listOf(Bone.FOOT_L, Bone.FOOT_R)) {
                assertTrue((struck[index].at(bone) - still[index].at(bone)).length < 0.004, "$name: $bone at $index")
            }
            assertTrue((struck.last().at(Bone.HEAD) - still.last().at(Bone.HEAD)).length < 0.001, "$name: he stands again as before")
            if (weapon == null) continue
            assertTrue(struck.all { it.palms() < 1.0 }, "$name: hands ${struck.maxOf { it.palms() }}")
            assertTrue(struck.indices.maxOf { still[it].barrel().y - struck[it].barrel().y } > 0.06, "$name: the gun dips")
        }
    }

    @Test
    fun `Jolts · chest and head tip away from the round on every side, his knees give and a shoulder is knocked round`() {
        val wrong = ArrayList<String>()
        for ((side, from) in sides) for (stance in Stance.entries) for (deed in listOf(Deed.WATCH, Deed.AIM, Deed.SURRENDER)) {
            val weapon = if (deed == Deed.SURRENDER) null else Weapon.AK
            fun run(events: (Int) -> List<Event>): List<Solved> {
                val world = yard().also { it.foe(1)!!.stance = stance }
                val body = FoeBody(1)
                return (1..50).map { tick ->
                    Rules.EMPTY.with(Stage.FIRE) { it.events += events(tick) }.step(world, Input())
                    body.observe(world, Doing(deed, 1, null, null, weapon))
                    body.sample(1.0)!!.let { solve(it.pose, it.placement) }
                }
            }
            val still = run { emptyList() }
            val struck = run { if (it == 20) listOf(hit(from)) else emptyList() }
            val away = Vec3(here.x - from.x, 0.0, here.y - from.y).unit()
            /** How far a bone tips the way the round goes, in degrees. */
            fun tips(bone: Bone) = (19..30).maxOf { i ->
                fun lean(bones: Solved) = (bones[bone].turn * Vec3.UP).let { Math.toDegrees(atan2(it dot away, it.y)) }
                lean(struck[i]) - lean(still[i])
            }
            fun twist() = (19..30).maxOf { i -> degrees((struck[i][Bone.CHEST].turn * Vec3(1.0, 0.0, 0.0)).let { it - Vec3.UP * it.y }, (still[i][Bone.CHEST].turn * Vec3(1.0, 0.0, 0.0)).let { it - Vec3.UP * it.y }) }
            val sinks = (19..30).maxOf { still[it][Bone.PELVIS].at.y - struck[it][Bone.PELVIS].at.y }
            val name = "$side, $stance, $deed"
            val after = Bone.entries.maxOf { (struck[36][it].at - still[36][it].at).length }
            // When he aims his knees are bent by 6 cm already.
            val down = if (stance != Stance.STAND) 0.05 else if (deed == Deed.AIM) 0.08 else 0.1
            if (stance == Stance.PRONE) {
                // He lies on what carries him. Only his head and shoulders jolt, and his hips and boots stay.
                val drops = (19..30).maxOf { still[it][Socket.EYES].at.y - struck[it][Socket.EYES].at.y }
                val rolls = (19..30).maxOf { struck[it][Bone.CHEST].turn.degreesTo(still[it][Bone.CHEST].turn) }
                val stays = (19..30).maxOf { i -> listOf(Bone.PELVIS, Bone.SHIN_L, Bone.SHIN_R, Bone.FOOT_L, Bone.FOOT_R).maxOf { (struck[i][it].at - still[i][it].at).length } }
                if (drops !in 0.012..0.10 || rolls !in 5.0..14.0 || stays > 0.005 || after > 0.002) wrong += "$name: eyes down %.3f, shoulders %.1f, hips and boots %.4f, after 17 ticks %.4f".format(drops, rolls, stays, after)
                continue
            }
            val shows = tips(Bone.CHEST) > 8 && tips(Bone.HEAD) > 11 && twist() > 9 && sinks > down
            if (!shows || after > 0.002) {
                wrong += "$name: chest %.1f, head %.1f, twist %.1f, hips down %.3f, after 17 ticks %.4f".format(tips(Bone.CHEST), tips(Bone.HEAD), twist(), sinks, after)
            }
        }
        assertTrue(wrong.isEmpty(), wrong.joinToString("\n", "\n"))
    }

    @Test
    fun `Jolts · hits from every side at once stay one stagger and no dance`() {
        val world = yard()
        val all = sides.values.toList()
        val take = play(world, 90, Deed.WATCH) { if (it in 15..60 && it % 2 == 0) listOf(hit(all[it / 2 % 4], 90.0, it % 3 == 0)) else emptyList() }
        val from = take[20]
        assertTrue(take.maxOf { (it.at(Bone.CHEST) - from.at(Bone.CHEST)).length } < 0.2, "${take.maxOf { (it.at(Bone.CHEST) - from.at(Bone.CHEST)).length }}")
        // One direction holds him bent back, without swinging up and down between the rounds.
        val burst = play(yard(), 60, Deed.WATCH) { if (it in 15..45 && it % 3 == 0) listOf(hit(there)) else emptyList() }
        val bent = (28 * 2..44 * 2).map { burst[it].at(Bone.CHEST).z }
        assertTrue(bent.max() - bent.min() < 0.02, "${bent.max() - bent.min()}")
    }

    @Test
    fun `Jolts · a round leaves on the line even while he is hit`() {
        val still = play(yard(), 40) { emptyList() }
        val both = play(yard(), 40) { tick -> buildList { if (tick in 15..30) add(hit(sides.values.elementAt(tick % 4))); if (tick == 24) add(shot(Weapon.AK)) } }
        assertTrue(degrees(both.end(24).barrel(), still.end(24).barrel()) < 0.1, "${degrees(both.end(24).barrel(), still.end(24).barrel())}")
        assertTrue(both.all { it.palms() < 1.0 })
    }

    @Test
    fun `Jolts · kicks and hits pass the common measures while he turns, for every gun`() {
        // Each gun is a world of its own, so they run side by side.
        FoeKind.entries.distinctBy { it.weapon }.parallelStream().forEach { kind ->
            val world = yard(kind)
            val take = play(world, 70, each = { world.foe(1)!!.heading = PI + 0.08 * sin(it / 5.0) }) { tick ->
                buildList { if (tick % 7 == 3) add(hit(sides.values.elementAt(tick / 7 % 4))); if (tick in 30..42 && tick % 3 == 0) add(shot(kind.weapon)) }
            }
            assertTrue(take.all { it.gun!!.weapon == Weapon.KHUKRI || it.palms() < 1.0 }, "$kind lets go")
            val measure = Measure(take)
            for ((worst, most) in listOf(measure.pastLimits() to 0.1, measure.sunk() to 1.0, measure.slide() to 1.0, measure.kick() to 6.0, measure.twitch() to 10.0)) {
                assertTrue(worst.value <= most, "$kind: $worst, at most $most")
            }
        }
    }

    @Test
    fun `Jolts · every man keeps his boots and ankles right when he is hit, however he stands`() {
        (1L..40L).toList().parallelStream().forEach { seed ->
            for (stance in listOf(Stance.STAND, Stance.CROUCH)) for (deed in listOf(Deed.WATCH, Deed.AIM)) {
                val world = yard().also { it.foe(1)!!.stance = stance }
                val take = play(world, 60, deed, seed = seed, each = { world.foe(1)!!.heading = PI + 0.3 * sin(it / 9.0) }) { tick ->
                    if (tick % 9 == 3) listOf(hit(sides.values.elementAt(tick / 9 % 4))) else emptyList()
                }
                val bare = play(yard().also { it.foe(1)!!.stance = stance }, 60, deed, seed = seed) { emptyList() }.last()
                for ((frame, man) in take.withIndex()) for (side in Side.entries.filter { man.at(foot(it)).y < bare.at(foot(it)).y + 0.01 }) {
                    val up = man.turn(foot(side)) * Vec3.UP
                    val tilt = Math.toDegrees(acos((up dot bare.turn(foot(side)) * Vec3.UP).coerceIn(-1.0, 1.0)))
                    assertTrue(tilt < 3.0, "man $seed, $stance, $deed: his $side boot tilts $tilt degrees at frame $frame")
                }
                val hips = take.map { it.at(Bone.PELVIS) }
                val shakes = (2 until hips.size).maxOf { ((hips[it] - hips[it - 1]) - (hips[it - 1] - hips[it - 2])).length * 60 }
                assertTrue(shakes < 1.5, "man $seed, $stance, $deed: his hips change their speed by $shakes m/s in half a tick")
            }
        }
    }

    @Test
    fun `Jolts · the same tick again changes nothing`() {
        val world = yard()
        val body = FoeBody(1)
        body.observe(world.also { Rules.EMPTY.step(it, Input()) })
        Rules.EMPTY.with(Stage.FIRE) { it.events += hit(there) }.step(world, Input())
        body.observe(world)
        val once = body.sample(0.8)!!.gun!!.frame
        body.observe(world)
        assertEquals(once, body.sample(0.8)!!.gun!!.frame)
    }
}
