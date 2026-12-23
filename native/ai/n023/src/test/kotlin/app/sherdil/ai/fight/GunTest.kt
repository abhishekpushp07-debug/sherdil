package app.sherdil.ai.fight

import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.Tell
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.CoverKind
import app.sherdil.rules.DT
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Posture
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.eyes
import app.sherdil.rules.forward
import app.sherdil.rules.headingOf
import app.sherdil.rules.hitChance
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.shootAt
import app.sherdil.rules.times
import app.sherdil.rules.turn
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** How foes use their guns in the real fight. The soldier stands still, holds his fire and cannot fall. */
class GunTest {
    private val rules = Rules.BASE.withFighting()
    private val soldier = Vec2(30.0, 10.0)

    private fun duel(
        cover: CoverKind? = CoverKind.SANDBAG_WALL, kind: FoeKind = FoeKind.BANDOOKCHI, seed: Long = 5, options: Options = Options(), metres: Double = 25.0,
    ): World = Scenario(
        "guns", Size(60.0, 60.0), soldier,
        cover = listOfNotNull(cover?.let { ScenarioCover(it, Shape.Box(33.0, 7.0 + metres, 3.0, 0.8)) }),
        foes = listOf(ScenarioFoe(100, kind, Vec2(30.0, 10.0 + metres))),
    ).world(seed, options).also { it.soldier.hp = 1e6 }

    private fun World.play(ticks: Int, each: (List<Event>) -> Unit = {}) = repeat(ticks) {
        rules.step(this, Input(holdFire = true))
        each(events)
    }

    private fun World.playUntil(done: () -> Boolean) {
        val start = tick
        while (!done()) {
            check(tick - start < 3000) { "It never happens" }
            play(1)
        }
    }

    private fun World.gun(foe: Foe) = Fighting.attach(this).gunOf(this, foe)

    @Test
    fun `Combat · an empty magazine is changed ducked`() {
        val full = FoeKind.BANDOOKCHI.weapon.magazine
        val reload = (FoeKind.BANDOOKCHI.weapon.reload / DT).roundToInt()
        for (cover in listOf(CoverKind.SANDBAG_WALL, CoverKind.STONE_WALL_HIGH, null)) {
            val world = duel(cover)
            val foe = world.foes[0]
            val gun = world.gun(foe)
            repeat(3) {
                var shots = 0
                world.playUntil {
                    shots += world.events.count { it is Event.Shot }
                    gun.rounds == 0
                }
                assertEquals(full, shots, "$cover")
                var ticks = 0
                var noises = 0
                world.playUntil {
                    noises += world.events.count { it is Event.Noise && it.radius == 5.0 && it.who == foe.id }
                    if (gun.rounds > 0) return@playUntil true
                    if (foe.stance == Stance.CROUCH) ticks++
                    assertTrue(foe.stance == Stance.CROUCH || ticks == 0, "$cover: he rises in the middle of it")
                    assertTrue(world.events.none { it is Event.Shot } || ticks == 0)
                    val spot = fighterOf(world, foe).spot
                    if (spot != null && ticks > 0) assertTrue(distance(foe.pos, spot.at) < 0.002, "$cover: he is not behind it")
                    false
                }
                assertTrue(ticks in reload - 1..reload + 1, "$cover: $ticks ticks")
                assertEquals(1, noises, "$cover")
                assertEquals(full, gun.rounds)
            }
        }
    }

    @Test
    fun `Combat · nothing saves him the rest of a reload`() {
        val reload = (FoeKind.BANDOOKCHI.weapon.reload / DT).roundToInt()
        val breaks = listOf<Pair<String, (World) -> Unit>>(
            "a new fight" to { Fighting.attach(it).standDown(it.foes[0]) },
            "his cover breaks" to { it.removeCover(it.cover[0].id) },
            "his cover breaks and nothing is left of it" to { it.removeCover(it.cover[0].id); fighterOf(it, it.foes[0]).spot = null },
            "he goes far" to { Fighting.attach(it).keepOnly(it, emptySet()) },
            "his hands are busy" to { fighterOf(it, it.foes[0]).busy = true },
            "his hands are busy at once" to { fighterOf(it, it.foes[0]).busy = true },
        )
        for ((name, happens) in breaks) {
            val world = duel()
            val foe = world.foes[0]
            val gun = world.gun(foe)
            world.playUntil { gun.rounds == 0 }
            var down = 0
            fun play() {
                world.play(1)
                if (foe.stance == Stance.CROUCH && gun.rounds == 0) down++
            }
            // In one case right after his last round, and otherwise in the middle of the reload.
            if (name != "his hands are busy at once") repeat(40) { play() }
            assertEquals(0, gun.rounds)
            happens(world)
            while (gun.rounds == 0) {
                check(world.tick < 3000)
                play()
            }
            assertTrue(down in reload - 2..reload + 2, "$name: $down ticks")
        }
    }

    @Test
    fun `Combat · enemy hit chance follows skill and difficulty`() {
        for (difficulty in Difficulty.entries) for (kind in FoeKind.entries) for (metres in listOf(3.0, 25.0, 34.8)) {
            val world = duel(cover = null, kind = kind, options = Options(difficulty), metres = metres)
            val foe = world.foes[0]
            val gun = world.gun(foe)
            assertEquals(0.0, shotChance(world, foe, gun), "He has not seen him yet")
            world.playUntil { Senses.of(world)[foe].seesNow }
            val rule = hitChance(world, foe, world.soldier, gun.weapon, gun.bloom)
            val wanted = if (rule == 0.0) 0.0 else (rule * kind.skill * SKILL.getValue(difficulty)).coerceIn(0.02, 0.95)
            assertEquals(wanted, shotChance(world, foe, gun), 1e-12, "$kind $difficulty $metres m")
            world.soldier.hp = 0.0
            assertEquals(0.0, shotChance(world, foe, gun))
        }
    }

    @Test
    fun `Combat · first shot waits the reaction time`() {
        for (difficulty in Difficulty.entries) for (kind in FoeKind.entries) {
            val world = duel(cover = null, kind = kind, options = Options(difficulty), metres = 20.0)
            val foe = world.foes[0]
            world.playUntil { Minds.of(world)[foe].state is State.Combat }
            val start = world.tick
            world.playUntil { world.events.any { it is Event.Shot } }
            // Never earlier than the end of his warning.
            val wanted = maxOf(WARNING.getValue(difficulty) * 30, kind.react * REACTION.getValue(difficulty) * 30)
            assertEquals(wanted, (world.tick - start).toDouble(), 1.0, "$kind $difficulty")
        }
    }

    @Test
    fun `Combat · losing sight for a moment does not make him wait again`() {
        val world = duel(cover = null, kind = FoeKind.NISHANCHI, metres = 20.0)
        val foe = world.foes[0]
        world.playUntil { world.events.any { it is Event.Shot } }
        val ready = fighterOf(world, foe).plan?.ready
        world.soldier.pos = Vec2(30.0, 59.0)
        world.playUntil { Minds.of(world)[foe].state is State.Lost }
        world.soldier.pos = soldier
        world.playUntil { Minds.of(world)[foe].state is State.Combat }
        assertEquals(ready, fighterOf(world, foe).plan?.ready)
    }

    @Test
    fun `Combat · a foe's round is a real shot`() {
        for ((difficulty, factor) in DAMAGE) {
            val world = duel(options = Options(difficulty))
            val foe = world.foes[0]
            val weapon = foe.kind.weapon
            var hits = 0
            var misses = 0
            world.play(1500) { events ->
                val shots = events.filterIsInstance<Event.Shot>()
                for (shot in shots) assertEquals(Event.Shot(foe.id, weapon, foe.pos, soldier, world.soldier.id), shot)
                assertEquals(shots.map { Event.Noise(foe.id, foe.pos, weapon.noise, height = foe.eyes) }, events.filterIsInstance<Event.Noise>().filter { it.radius == weapon.noise })
                val landed = events.filterIsInstance<Event.Hit>()
                val missed = events.filterIsInstance<Event.Miss>()
                assertEquals(shots.size, landed.size + missed.size)
                assertEquals(missed.size, events.count { it is Event.Impact })
                for (hit in landed) {
                    assertEquals(foe.id, hit.who)
                    // The damage of the gun at 25 m or so, which is its best range, times the difficulty once.
                    val body = weapon.damage * factor
                    assertEquals(if (hit.head) body * HEAD else body, hit.damage, 1e-6, "$difficulty")
                }
                hits += landed.size
                misses += missed.size
            }
            assertTrue(hits > 10 && misses > 10, "$hits hits and $misses misses")
            assertTrue(world.soldier.hp < 1e6)
        }
    }

    @Test
    fun `Combat · up for one burst then down`() {
        for (kind in listOf(FoeKind.BANDOOKCHI, FoeKind.DHAAVA)) for (cover in listOf(CoverKind.SANDBAG_WALL, CoverKind.STONE_WALL_HIGH)) for (seed in 1L..4L) {
            val name = "$kind $cover $seed"
            val world = duel(cover, kind, seed)
            val foe = world.foes[0]
            val gun = world.gun(foe)
            world.playUntil { foe.stance == Stance.CROUCH }
            var down = 0
            var burst = 0
            var dry = false
            val waits = mutableListOf<Int>()
            world.play(1500) { events ->
                val spot = fighterOf(world, foe).spot!!
                val shots = events.count { it is Event.Shot }
                burst += shots
                val behind = distance(foe.pos, spot.at) < 0.002
                assertEquals(if (foe.stance == Stance.CROUCH) Posture.OPEN else Posture.PEEK, foe.posture, name)
                if (foe.stance == Stance.CROUCH) {
                    assertTrue(behind, "$name: he ducks beside his cover")
                    if (burst > 0) {
                        // The end of the magazine can cut a burst short.
                        assertTrue(burst == kind.weapon.burstRounds || gun.rounds == 0, "$name: $burst rounds")
                        burst = 0
                    }
                    dry = dry || gun.rounds == 0
                    down++
                } else if (down > 0) {
                    if (!dry) waits += down
                    down = 0
                    dry = false
                }
            }
            assertTrue(waits.size > 8 && waits.drop(1).all { it in 24..48 }, "$name: $waits")
            assertTrue(waits.toSet().size > 4, "$name: $waits")
        }
    }

    @Test
    fun `Combat · the head shows half a second early`() {
        for (cover in listOf(CoverKind.SANDBAG_WALL, CoverKind.STONE_WALL_HIGH, null)) {
            val world = duel(cover)
            val foe = world.foes[0]
            foe.hp = 1e6
            world.soldier.stance = Stance.CROUCH
            var tell = -100L
            var rises = 0
            var hurt = 0
            world.play(1500) { events ->
                events.filterIsInstance<Tell>().filter { it.act == Act.SHOT }.forEach {
                    tell = world.tick
                    assertEquals(0.8, it.seconds)
                    rises++
                }
                val waiting = world.tick - tell in 0 until 24
                if (waiting) {
                    assertTrue(foe.aiming && foe.stance == Stance.STAND, "$cover")
                    assertTrue(events.none { it is Event.Shot }, "$cover: he fires ${world.tick - tell} ticks after his warning")
                    assertTrue(hitChance(world, world.soldier, foe, Weapon.INSAS) > 0.0, "$cover: he cannot be hit")
                    shootAt(world, world.soldier, Weapon.INSAS, foe, hitChance(world, world.soldier, foe, Weapon.INSAS))
                    hurt += world.events.count { it is Event.Hit && it.target == foe.id }
                } else if (events.any { it is Event.Shot }) assertTrue(world.tick - tell in 24..39, "$cover: no warning")
            }
            assertTrue(rises > 10 && hurt > 5, "$cover: $rises warnings and $hurt hits")
        }
    }

    @Test
    fun `Combat · a man whose way back is blocked does not reload upright beside his cover`() {
        val world = duel(CoverKind.STONE_WALL_HIGH)
        val foe = world.foes[0]
        val gun = world.gun(foe)
        world.playUntil { gun.rounds == 0 }
        val spot = fighterOf(world, foe).spot!!
        val middle = Vec2((spot.at.x + spot.peek.x) / 2, spot.at.y)
        assertTrue(distance(foe.pos, spot.at) > 0.5)
        world.addCover(CoverKind.ROCK, Shape.Box(middle.x - 0.05, middle.y - 0.4, 0.1, 1.5))
        var down = 0
        while (gun.rounds == 0) {
            check(world.tick < 3000)
            world.play(1)
            if (gun.rounds == 0 && foe.stance == Stance.CROUCH) down++
        }
        assertTrue(down in 76..80, "$down ticks down")
    }

    @Test
    fun `Combat · nobody fires where he does not look`() {
        for (kind in listOf(FoeKind.MACHINEGUN, FoeKind.BANDOOKCHI)) for (cover in listOf(null, CoverKind.SANDBAG_WALL)) {
            val world = duel(cover, kind)
            val foe = world.foes[0]
            var shots = 0
            var tells = 0
            world.play(1500) { events ->
                val off = abs(turn(foe.heading, headingOf(soldier - foe.pos)))
                if (events.any { it is Event.Shot }) {
                    shots++
                    assertTrue(off < 0.1, "$kind $cover: he fires $off beside his heading")
                }
                if (events.any { it is Tell }) {
                    tells++
                    assertTrue(off < 0.1, "$kind $cover: he warns before he has turned")
                }
                // Something turns him away while he is up, now and then.
                if (world.tick % 200 == 0L) foe.heading += 1.5
            }
            assertTrue(shots > 15 && tells > 5, "$kind $cover: $shots shots and $tells warnings")
        }
    }

    @Test
    fun `Combat · his reaction starts again after two seconds up without sight`() {
        // In the open he is always up. The brick wall in the corner hides the soldier.
        for (kind in listOf(FoeKind.BANDOOKCHI, FoeKind.NISHANCHI)) for (away in listOf(20, 57, 63, 120)) {
            val world = duel(cover = null, kind = kind, metres = 20.0)
            val foe = world.foes[0]
            world.addCover(CoverKind.BRICK_WALL, Shape.Box(44.0, 9.0, 12.0, 1.0))
            world.playUntil { world.events.any { it is Event.Shot } }
            world.play(100)
            world.playUntil { fighterOf(world, foe).plan?.step == Step.DOWN && Senses.of(world)[foe].seesNow }
            world.soldier.pos = Vec2(50.0, 5.0)
            world.playUntil { !Senses.of(world)[foe].seesNow }
            world.play(away - 1)
            world.soldier.pos = soldier
            world.playUntil { Senses.of(world)[foe].seesNow }
            val back = world.tick
            world.playUntil { world.events.any { it is Event.Shot } && world.events.none { it is BlindShot } }
            val waited = (world.tick - back).toInt()
            val reaction = kind.react * 30
            if (away > 60) assertTrue(waited >= reaction - 1, "$kind away $away ticks: $waited ticks of $reaction")
            else assertTrue(fighterOf(world, foe).plan!!.ready < back, "$kind away $away ticks: he waits again")
        }
    }

    @Test
    fun `Combat · a long reload is no reason to wait again`() {
        val world = duel(kind = FoeKind.MACHINEGUN)
        val foe = world.foes[0]
        val gun = world.gun(foe)
        world.playUntil { gun.rounds == 0 }
        val ready = fighterOf(world, foe).plan?.ready
        world.playUntil { gun.rounds > 0 }
        world.playUntil { world.events.any { it is Event.Shot } }
        assertEquals(ready, fighterOf(world, foe).plan?.ready)
    }

    @Test
    fun `Combat · he never stays up for long at a man he cannot turn to`() {
        for (cover in listOf(CoverKind.SANDBAG_WALL, null)) {
            val world = duel(cover, FoeKind.MACHINEGUN)
            val foe = world.foes[0]
            world.playUntil { fighterOf(world, foe).plan?.step == Step.DOWN && world.tick > 100 }
            var angle = foe.heading + 0.5
            var up = 0
            var most = 0
            var looks = 0
            repeat(600) {
                angle += Math.toRadians(2.0)
                world.soldier.pos = foe.pos + forward(angle) * 15.0
                world.believes(foe, world.soldier.pos)
                world.play(1)
                val looking = fighterOf(world, foe).plan?.step == Step.LOOK
                if (looking) looks++
                up = if (looking) up + 1 else 0
                most = maxOf(most, up)
            }
            // With cover he is mostly on the way round it.
            assertTrue((looks > 10 || cover != null) && most <= 31, "$cover: $looks ticks up and $most of them together")
        }
    }

    @Test
    fun `Combat · a man whose hiding place is taken while he is up does not reload in full view`() {
        // The crate stands on his place or beside it, so it may stop him dead or let him slide along it.
        for (x in listOf(-0.4, -0.2, 0.0, 0.2, 0.4)) for (y in listOf(-0.2, 0.0, 0.2, 0.4)) {
            val world = Scenario(
                "taken", Size(60.0, 60.0), soldier, listOf(ScenarioCover(CoverKind.STONE_WALL_HIGH, Shape.Box(28.5, 30.0, 3.0, 0.8))),
                foes = listOf(ScenarioFoe(100, FoeKind.BANDOOKCHI, Vec2(33.5, 34.0))),
            ).world(1).also { it.soldier.hp = 1e6 }
            val foe = world.foes[0]
            val gun = world.gun(foe)
            world.playUntil { fighterOf(world, foe).plan?.step == Step.FIRE }
            gun.rounds = 1
            val at = checkNotNull(fighterOf(world, foe).spot).at
            world.addCover(CoverKind.CRATE, Shape.Box(at.x + x - 0.25, at.y + y - 0.25, 0.5, 0.5))
            world.playUntil { gun.rounds == 0 }
            var upright = 0
            while (gun.rounds == 0) {
                check(world.tick < 2000) { "$x $y: he never reloads" }
                world.play(1)
                if (foe.stance != Stance.CROUCH && fighterOf(world, foe).plan?.step == Step.DOWN) upright++
            }
            assertTrue(upright < 12, "$x $y: he stood for $upright ticks")
        }
    }

    private companion object {
        val DAMAGE = mapOf(Difficulty.RANGROOT to 0.35, Difficulty.JAWAN to 0.5, Difficulty.COMMANDO to 0.7, Difficulty.SHERDIL to 0.9)
        const val HEAD = 2.2
        val SKILL = mapOf(Difficulty.RANGROOT to 0.8, Difficulty.JAWAN to 1.0, Difficulty.COMMANDO to 1.15, Difficulty.SHERDIL to 1.25)
        val REACTION = mapOf(Difficulty.RANGROOT to 1.4, Difficulty.JAWAN to 1.0, Difficulty.COMMANDO to 0.8, Difficulty.SHERDIL to 0.65)
        private val WARNING = mapOf(Difficulty.RANGROOT to 1.1, Difficulty.JAWAN to 0.8, Difficulty.COMMANDO to 0.65, Difficulty.SHERDIL to 0.6)
    }
}
