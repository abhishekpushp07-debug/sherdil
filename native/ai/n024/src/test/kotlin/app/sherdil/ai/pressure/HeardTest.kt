package app.sherdil.ai.pressure

import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.Tell
import app.sherdil.ai.senses.Heard
import app.sherdil.ai.senses.Hearing
import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.Sense
import app.sherdil.ai.senses.Senses
import app.sherdil.ai.senses.Sound
import app.sherdil.ai.senses.raise
import app.sherdil.rules.Cause
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Size
import app.sherdil.rules.Slot
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stage
import app.sherdil.rules.Surface
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.Weather
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.eyes
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.shootAt
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** At night a man sees half as far as by day, but he hears the soldier's rifle from 80 metres. */
class HeardTest {
    private val place = Vec2(50.0, 50.0)

    /** The soldier behind sandbags, and men at these places who look at him. */
    private fun night(vararg at: Vec2, kind: FoeKind = FoeKind.DHAAVA) =
        World(7, Size(100.0, 100.0), Soldier(0, place, 1e9), nextId = 1, weather = Weather.NIGHT).also {
            it.soldier.hand = Slot.KHUKRI
            it.piece(CoverKind.SANDBAG_WALL, 45.0, 48.8, 55.0, 49.4)
            for (each in at) it.man(each.x, each.y, kind).heading = headingOf(place - each)
        }

    /** Ducks or stands for so many ticks. What is given for a tick, counted from here, happens when shots are fired. */
    private fun World.wait(ticks: Int, vararg acts: Pair<Int, World.() -> Unit>, ducks: Boolean = true, each: World.() -> Unit = {}) {
        val start = tick
        val rules = Rules.BASE.with(Stage.FIRE) { world -> acts.forEach { (at, act) -> if (world.tick - start == at.toLong()) world.act() } }.withPressure()
        repeat(ticks) {
            rules.step(this, Input(aad = ducks, holdFire = true))
            each()
        }
    }

    private val fires: World.() -> Unit = { shootAt(this, soldier, Weapon.INSAS, foes[0], chance = 0.0) }
    private fun World.sound(radius: Double) { events += Event.Noise(soldier.id, soldier.pos, radius, soldier.raised, height = soldier.eyes - soldier.raised) }
    private val shot: World.() -> Unit = { sound(80.0) }
    private fun World.shout(at: Vec2) {
        Senses.of(this)[foes[0]].heard = Heard(at, tick, radius = 25.0, blur = 0.0)
        raise(this, foes[0], Notice.ALERT, at)
    }

    private fun World.neverSaw(foe: Foe) = Senses.of(this)[foe].lastSeen == null
    private fun World.front(foe: Foe) = Pressure.of(this).flanks[foe.id]?.front

    @Test
    fun `Flank · shot at out of the dark, a rusher goes round`() {
        val world = night(Vec2(50.0, 10.0))
        val man = world.foes[0]
        world.wait(5)
        assertEquals(null, world.front(man))
        world.wait(4, 0 to fires)
        assertTrue(world.neverSaw(man))
        assertEquals(place, world.front(man)?.at)
        assertEquals(0.0, world.front(man)?.heading, "He takes it that the soldier faces him")
        var arrived = false
        world.wait(500) { arrived = arrived || !inFrontArc(place, 0.0, man.pos) && distance(man.pos, place) < 11 }
        assertTrue(arrived, "He is at ${man.pos}")
    }

    @Test
    fun `Flank · stopped out of the dark, he goes round again once a shot comes from elsewhere`() {
        for ((metres, goes) in listOf(1.9 to false, 2.1 to true)) {
            val world = night(Vec2(50.0, 10.0))
            val man = world.foes[0]
            world.wait(20, 0 to fires)
            world.wait(3, 0 to { events += Event.Hit(null, man.id, man.pos, 1.0, Cause.FALL, man.pos, null, null, false) })
            assertEquals(false, Pressure.of(world).flanks[man.id]?.runs, "Something hit him")
            world.soldier.pos = place + Vec2(metres, 0.0)
            world.wait(5, 0 to fires)
            assertTrue(world.neverSaw(man))
            assertEquals(goes, Pressure.of(world).flanks[man.id]?.runs, "The shot came from $metres m beside the last one")
        }
    }

    @Test
    fun `Flank · a sound of forty metres is a shot`() {
        val world = night(Vec2(50.0, 26.0))
        world.wait(5, 0 to { sound(Hearing.ALARM_METRES) })
        assertEquals(place, remembered(world, world.foes[0])?.at)
    }

    @Test
    fun `Flank · after his search the shot is gone although it was the last sound he heard`() {
        val world = night(Vec2(50.0, 24.0), kind = FoeKind.GOLABAAZ); val man = world.foes[0]
        Pressure.of(world).hold = true
        world.wait(2, 0 to shot)
        assertEquals(1, Pressure.of(world).shots.size)
        world.soldier.pos = Vec2(95.0, 95.0)
        repeat(4000) { if (Minds.of(world)[man].state != State.Routine) world.wait(1) }
        assertEquals(State.Routine, Minds.of(world)[man].state)
        world.wait(3)
        assertEquals(emptyMap(), Pressure.of(world).shots)
    }

    @Test
    fun `Flank · who saw him but not his front takes it that he faced him`() {
        val world = night(Vec2(50.0, 32.0)); val man = world.foes[0]
        world.soldier.heading = 1.0
        world.wait(20, ducks = false)
        val sense = Senses.of(world)[man]
        assertNotNull(sense.lastSeenHeading)
        Sense::class.java.getDeclaredField("lastSeenHeading").also { it.isAccessible = true }.set(sense, null)
        world.soldier.pos = Vec2(50.0, 20.0)
        sense::class.java.getDeclaredField("lastSeen").also { it.isAccessible = true }.set(sense, Vec2(60.0, 32.0))
        assertEquals(headingOf(man.pos - Vec2(60.0, 32.0)), newest(world, man)!!.front.heading, 1e-9)
    }

    @Test
    fun `Flank · a hurt man who glimpsed him here and hears him fire there does not flee from here`() {
        val world = night(Vec2(50.0, 32.0), kind = FoeKind.BANDOOKCHI); val man = world.foes[0]
        // One look, too short to be sure.
        repeat(20) { if (Senses.of(world)[man].lastSeen == null) world.wait(1, ducks = false) }
        assertEquals(place, Senses.of(world)[man].lastSeen)
        world.soldier.pos = Vec2(85.0, 50.0)
        world.wait(1, 0 to shot)
        man.hp = 20.0
        world.wait(5) { assertEquals(emptyMap(), Pressure.of(this).hurt, "He is after the shot: ${Minds.of(this)[man].state}") }
        assertTrue(Minds.of(world)[man].state is State.Alert)
        assertEquals(Vec2(85.0, 50.0), quarry(world, man)?.at)
    }

    @Test
    fun `Flank · two men push to the place of the shot and not to where he slipped away to`() {
        val world = night(Vec2(47.0, 25.0), Vec2(53.0, 25.0), kind = FoeKind.BANDOOKCHI)
        for (man in world.foes) Pressure.of(world).used[man.id] = 1
        world.wait(1, 0 to shot)
        world.soldier.pos = Vec2(75.0, 60.0)
        var seen = false
        world.wait(400) {
            if (seen || Pressure.of(this).pushes.isEmpty()) return@wait
            seen = true
            assertEquals(2, Pressure.of(this).pushes.size, "Both go")
            for (spot in Pressure.of(this).pushes.values) assertTrue(distance(spot.at, place) <= 8.0, "$spot")
        }
        assertTrue(seen)
    }

    @Test
    fun `Flank · a hurt man whose warning is over throws before he falls back`() {
        val world = night(Vec2(50.0, 32.0), kind = FoeKind.GOLABAAZ); val man = world.foes[0]
        world.wait(1, 0 to shot)
        man.hp = 20.0
        repeat(400) { if (Pressure.of(world).windUp == null) world.wait(1) }
        assertNotNull(Pressure.of(world).windUp)
        assertNull(Senses.of(world)[man].lastSeen)
        world.wait(10)
        var thrown = 0
        world.wait(40, ducks = false) { thrown += events.count { it is Danger && it.by == man.id } }
        assertNotNull(Senses.of(world)[man].lastSeen, "He saw him")
        assertEquals(1, thrown)
    }

    /** The first tick in which he throws, always unseen and at the place of the shots. */
    private fun throwsAt(metres: Double, vararg shots: Int): Long {
        val world = night(Vec2(50.0, 50.0 - metres), kind = FoeKind.GOLABAAZ)
        var began: Long? = null
        world.wait(600, *shots.map { it to fires }.toTypedArray()) {
            if (began != null || events.none { it is Tell && it.act == Act.THROW }) return@wait
            began = tick
            assertTrue(neverSaw(foes[0]))
            assertTrue(distance(foes[0].pos, place) <= 30.0)
            assertEquals(place, Pressure.of(this).windUp?.target)
        }
        return assertNotNull(began, "Nobody threw from $metres m")
    }

    @Test
    fun `Flank · six seconds after a shot out of the dark a grenade flies at that place`() {
        assertTrue(throwsAt(28.0, 0) in 181L..184L)
        // He counts from the last shot, which ends with tick 101.
        assertTrue(throwsAt(28.0, 0, 100) in 281L..284L)
        // First he comes into range.
        assertTrue(throwsAt(40.0, 0) > 180)
    }

    @Test
    fun `Flank · six seconds after a shot out of the dark two men push`() {
        val world = night(Vec2(47.0, 15.0), Vec2(53.0, 15.0), kind = FoeKind.BANDOOKCHI)
        for (man in world.foes) Pressure.of(world).used[man.id] = 1
        var began: Long? = null
        world.wait(400, 0 to fires) {
            if (began == null && Pressure.of(this).pushes.isNotEmpty()) {
                began = tick
                assertTrue(foes.all { neverSaw(it) })
            }
        }
        assertTrue(assertNotNull(began) in 181L..260L, "They push at $began")
    }

    @Test
    fun `Flank · no other sound, no shout and no felt round tells him the place`() {
        /** The place he knows after this has happened 24 metres from him. */
        fun after(wall: Boolean = false, hears: Boolean = true, act: World.() -> Unit): Vec2? {
            val world = night(Vec2(50.0, 26.0), Vec2(80.0, 26.0))
            if (wall) world.piece(CoverKind.HUT_WALL, 40.0, 35.0, 60.0, 35.3)
            world.wait(30, 5 to act)
            val man = world.foes[0]
            assertTrue(world.neverSaw(man))
            assertEquals(hears, Senses.of(world)[man].heard != null, "He notices it")
            return world.front(man)?.at
        }
        assertEquals(place, after { sound(Weapon.INSAS.noise) })
        assertEquals(place, after { sound(Weapon.PISTOL.noise) }, "The quietest shot")

        assertEquals(null, after(wall = true) { sound(Weapon.INSAS.noise) }, "A shot behind a wall")
        assertEquals(null, after { events += Event.Step(soldier.id, soldier.pos, Surface.WOOD, 30.0) }, "Steps")
        assertEquals(null, after { sound(Sound.KICKED_DOOR.radius) }, "A door")
        assertEquals(null, after { sound(28.0) }, "A shot through a suppressor")
        assertEquals(null, after { sound(Sound.BLAST.radius) }, "A grenade that bursts")
        assertEquals(null, after(hears = false) { shootAt(this, foes[1], Weapon.AK, soldier, chance = 0.0) }, "The shot of a mate")
        assertEquals(null, after {
            shout(place)
        }, "A shout")
        assertEquals(null, after {
            shootAt(this, soldier, Weapon.INSAS, foes[0], chance = 0.0)
            // Only the round is left.
            events.removeAll { it is Event.Noise }
        }, "A round he feels")
    }

    @Test
    fun `Flank · steps after the shot do not make him forget it`() {
        val world = night(Vec2(50.0, 24.0), kind = FoeKind.GOLABAAZ)
        var began: Long? = null
        world.wait(200, 0 to fires, 60 to { events += Event.Step(soldier.id, soldier.pos, Surface.WOOD, 30.0) }) {
            if (began == null && Pressure.of(this).windUp != null) began = tick
        }
        assertTrue(assertNotNull(began) in 181L..184L, "He counts from the shot and not from the steps, and throws at $began")
    }

    @Test
    fun `Flank · who fires and slips away is hunted where he was`() {
        for (kind in listOf(FoeKind.DHAAVA, FoeKind.GOLABAAZ)) {
            val world = night(Vec2(50.0, 24.0), kind = kind)
            val man = world.foes[0]
            var acted = false
            world.wait(1, 0 to fires)
            world.soldier.pos = Vec2(90.0, 90.0)
            world.wait(200) {
                val at = front(man)?.at ?: Pressure.of(this).windUp?.target ?: return@wait
                acted = true
                assertEquals(place, at)
            }
            assertTrue(acted, "The ${kind.id} goes there")
        }
    }

    @Test
    fun `Flank · the newest place counts, seen or heard`() {
        val world = night(Vec2(50.0, 32.0))
        val man = world.foes[0]
        world.soldier.heading = PI / 2
        // Standing up he is seen, and his shots do not change what the man sees.
        world.wait(20, ducks = false)
        assertTrue(Senses.of(world)[man].seesNow)
        Pressure.of(world).hold = true
        world.wait(1, 0 to { sound(80.0) }, ducks = false)
        assertEquals(PI / 2, remembered(world, man)?.heading, "He sees where he faces")

        world.soldier.pos = Vec2(80.0, 60.0)
        world.wait(10)
        assertEquals(place, remembered(world, man)?.at)
        // His mind follows in the next tick.
        world.wait(2, 0 to { sound(80.0) })
        assertEquals(world.soldier.pos, remembered(world, man)?.at, "He heard him later than he saw him")
        assertEquals(headingOf(man.pos - world.soldier.pos), checkNotNull(remembered(world, man)).heading, 0.05)

        world.soldier.pos = place
        world.soldier.heading = PI / 2
        world.wait(10, ducks = false) { Senses.of(this)[man].let { if (it.seesNow) assertEquals(place, remembered(this, man)?.at) } }
        assertEquals(PI / 2, remembered(world, man)?.heading, "He saw him later than he heard him")
    }

    @Test
    fun `Flank · a hurt man flees only from a soldier he has seen`() {
        val world = night(Vec2(50.0, 24.0), kind = FoeKind.BANDOOKCHI)
        world.foes[0].hp = 20.0
        world.wait(100, 0 to fires) { assertEquals(emptyMap(), Pressure.of(this).hurt) }
    }

    @Test
    fun `Flank · the shots a man heard are forgotten with him`() {
        val world = night(Vec2(50.0, 24.0))
        world.wait(2, 0 to fires)
        assertEquals(1, Pressure.of(world).shots.size)
        world.foes.clear()
        world.wait(1)
        assertEquals(emptyMap(), Pressure.of(world).shots)
    }

    @Test
    fun `Flank · a shout or steps elsewhere after the shot do not make him forget it, and a later shot counts`() {
        val away = Vec2(70.0, 20.0)
        val step: World.() -> Unit = { events += Event.Step(soldier.id, away, Surface.WOOD, 30.0) }
        for (later in listOf(step, { shout(away) })) {
            val rusher = night(Vec2(50.0, 24.0))
            rusher.wait(60, 0 to fires, 20 to later)
            assertEquals(away, Senses.of(rusher)[rusher.foes[0]].heard?.at)
            assertEquals(place, rusher.front(rusher.foes[0])?.at)

            val thrower = night(Vec2(50.0, 24.0), kind = FoeKind.GOLABAAZ)
            thrower.wait(186, 0 to fires, 60 to later)
            assertEquals(place, Pressure.of(thrower).windUp?.target)
        }

        val world = night(Vec2(50.0, 24.0))
        world.wait(30, 0 to fires, 10 to { shout(away) })
        world.soldier.pos = Vec2(56.0, 50.0)
        world.wait(2, 0 to { sound(80.0) })
        assertEquals(world.soldier.pos, world.front(world.foes[0])?.at)
    }

    @Test
    fun `Flank · once he has given up his search, a shout does not bring back the old shot`() {
        val world = night(Vec2(50.0, 24.0), kind = FoeKind.GOLABAAZ)
        val man = world.foes[0]
        Pressure.of(world).hold = true
        world.wait(1, 0 to fires)
        // He searches, finds nothing and goes back to his work.
        world.soldier.pos = Vec2(95.0, 95.0)
        repeat(4000) { if (it == 0 || Minds.of(world)[man].state != State.Routine) world.wait(2) }
        assertEquals(State.Routine, Minds.of(world)[man].state)
        Pressure.of(world).hold = false
        man.pos = Vec2(50.0, 24.0)
        world.wait(60, 0 to { shout(Vec2(70.0, 20.0)) }) { assertEquals(null, Pressure.of(this).windUp) }
        assertTrue(Minds.of(world)[man].state is State.Alert)
    }
}
