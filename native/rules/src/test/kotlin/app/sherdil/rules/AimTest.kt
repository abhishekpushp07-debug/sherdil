package app.sherdil.rules

import kotlin.math.PI
import kotlin.math.nextUp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AimTest {
    @Test
    fun `Aim · range factor falls from r_opt to r_max`() {
        for ((metres, factor) in listOf(
            0.0 to 1.0, 45.0 to 1.0, 77.5 to 0.675, 110.0 to 0.35, 126.0 to 0.35, 126.5 to 0.35, 126.5.nextUp() to 0.0, 127.0 to 0.0,
        )) assertEquals(factor, rangeFactor(Weapon.INSAS, metres), "$metres m")

        for ((metres, factor) in listOf(
            51.0 to 1.0, 51.75 to 1.0, 89.125 to 0.675, 126.5 to 0.35, 145.475 to 0.35, 145.475.nextUp() to 0.0,
        )) assertEquals(factor, rangeFactor(Weapon.INSAS, metres, boost = 1.15), 1e-12, "$metres m from high ground")
    }

    @Test
    fun `Aim · no gun keeps its full chance past its best range or any chance past its reach`() {
        for (weapon in Weapon.entries) for (boost in listOf(1.0, 1.15)) {
            val best = weapon.bestRange * boost
            val most = weapon.maxRange * boost
            fun factor(metres: Double) = rangeFactor(weapon, metres, boost)
            assertEquals(1.0, factor(best - 1e-9), weapon.id)
            assertTrue(factor(best + 0.01) < 1.0, weapon.id)
            assertEquals(0.35, factor(most + 1e-9), weapon.id)
            assertEquals(0.35, factor(most * 1.15 - 1e-9), weapon.id)
            assertEquals(0.0, factor(most * 1.15 + 1e-9), weapon.id)
            // A blade has one range, so there is nothing to fall through.
            if (best < most) assertEquals(0.675, factor((best + most) / 2), 1e-12, weapon.id)
        }
    }

    private val field = Scenario("field", Size(200.0, 120.0), soldier = Vec2(10.0, 20.0))

    @Test
    fun `Aim · stance and movement factors`() {
        assertEquals(listOf(1.0, 1.15, 1.3), Stance.entries.map { it.row.accuracy })

        val world = field.world(seed = 7)
        val soldier = world.soldier
        fun play(input: Input, gait: Gait, rifle: Double, pistol: Double) {
            Rules.BASE.step(world, input)
            assertEquals(gait, soldier.gait, "$input")
            assertEquals(rifle, moveFactor(Weapon.INSAS, soldier.gait), "Rifle with $input")
            assertEquals(pistol, moveFactor(Weapon.PISTOL, soldier.gait), "Pistol with $input")
        }
        play(Input(), Gait.STILL, 1.0, 1.0)
        play(Input(mx = 0.4), Gait.WALK, 0.7, 0.85)
        play(Input(mx = 1.0), Gait.RUN, 0.35, 0.425)
        play(Input(mx = 1.0, sprint = true), Gait.SPRINT, 0.0, 0.0)
        for ((stance, ticks) in listOf(Stance.CROUCH to CROUCH_TICKS, Stance.PRONE to PRONE_TICKS)) {
            repeat(ticks) { Rules.BASE.step(world, Input(stance = stance)) }
            assertEquals(stance, soldier.stance)
            val from = soldier.pos.x
            play(Input(mx = 1.0, sprint = true), Gait.WALK, 0.7, 0.85)
            assertTrue(soldier.pos.x > from, "He moves while $stance")
        }
    }

    @Test
    fun `Aim · a man held back by a wall aims as if he stood still`() {
        val wall = ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(10.35, 18.0, 1.0, 4.0))
        val foe = ScenarioFoe(5, FoeKind.BANDOOKCHI, Vec2(10.0, 50.0))
        val world = field.copy(cover = listOf(wall), foes = listOf(foe)).world(seed = 7)
        fun chance() = hitChance(world, world.soldier, world.foes[0], Weapon.INSAS)
        Rules.BASE.step(world, Input(mx = 1.0))
        assertEquals(0.74, chance(), 1e-12)
        Rules.BASE.step(world, Input(mx = -1.0))
        assertEquals(0.74 * 0.35, chance(), 1e-12)
    }

    /** A soldier with one foe ten metres north of him, so the line of a shot is exact. */
    private fun duel(cover: List<ScenarioCover> = emptyList()) = field.copy(
        soldier = Vec2(20.0, 20.0), cover = cover, foes = listOf(ScenarioFoe(5, FoeKind.BANDOOKCHI, Vec2(20.0, 10.0))),
    ).world(seed = 7)

    private fun World.exposure() = targetFactor(this, soldier, foes[0])

    @Test
    fun `Aim · target state sets the factor`() {
        val world = duel()
        val foe = world.foes[0]
        assertEquals(1.0, world.exposure())
        for ((velocity, factor) in listOf(
            Vec2(0.99, 0.0) to 1.0, Vec2(1.0, 0.0) to 1.0, Vec2(1.01, 0.0) to 0.8, Vec2(-2.0, 0.0) to 0.8,
            Vec2(0.0, -2.0) to 1.0, Vec2(0.0, 2.0) to 1.0, Vec2(2.0, -2.0) to 1.0, Vec2(2.0, 2.0) to 1.0,
            Vec2(2.01, -2.0) to 0.8, Vec2(-2.01, 2.0) to 0.8, Vec2(1.99, 2.0) to 1.0,
        )) {
            foe.velocity = velocity
            assertEquals(factor, world.exposure(), "$velocity")
        }

        foe.velocity = Vec2(0.0, 0.0)
        foe.stance = Stance.PRONE
        assertEquals(0.7, world.exposure())
        foe.stance = Stance.STAND
        foe.posture = Posture.PEEK
        assertEquals(0.5, world.exposure())

        foe.posture = Posture.SHIELD
        val towards = PI
        for ((off, factor) in listOf(
            0.0 to 0.0, PI / 3 - 1e-9 to 0.0, PI / 3 + 1e-9 to 1.0, PI to 1.0,
        )) for (side in listOf(-1, 1)) {
            foe.heading = towards + side * off
            assertEquals(factor, world.exposure(), "Shield $off from the front")
        }
        // With the soldier to the north the front is heading 0, so nothing rounds the edge itself.
        world.soldier.pos = Vec2(20.0, 5.0)
        for (heading in listOf(-PI / 3, PI / 3)) {
            foe.heading = heading
            assertEquals(0.0, world.exposure(), "Shield exactly 60 degrees from the front")
        }
    }

    @Test
    fun `Aim · across and in front are measured from the line of the shot`() {
        val world = duel()
        val foe = world.foes[0]
        foe.pos = Vec2(30.0, 20.0)
        foe.velocity = Vec2(0.0, 2.0)
        assertEquals(0.8, world.exposure(), "Crossing a shot that goes east")
        foe.velocity = Vec2(2.0, 0.0)
        assertEquals(1.0, world.exposure(), "Running straight away to the east")

        foe.velocity = Vec2(0.0, 0.0)
        foe.posture = Posture.SHIELD
        foe.heading = -PI / 2
        assertEquals(0.0, world.exposure(), "Shield towards the soldier in the west")
        foe.heading = PI
        assertEquals(1.0, world.exposure(), "Shield towards the empty south")
    }

    @Test
    fun `Aim · the lowest matching factor wins`() {
        val world = duel()
        val foe = world.foes[0]
        for (posture in Posture.entries) for (stance in Stance.entries) for (crossing in listOf(false, true)) for (facing in listOf(false, true)) {
            foe.posture = posture
            foe.stance = stance
            foe.velocity = if (crossing) Vec2(2.0, 0.0) else Vec2(0.0, 0.0)
            foe.heading = if (facing) PI else 0.0
            val matching = listOf(
                1.0,
                if (crossing) 0.8 else 1.0,
                if (stance == Stance.PRONE) 0.7 else 1.0,
                if (posture == Posture.PEEK) 0.5 else 1.0,
                if (posture == Posture.SHIELD && facing) 0.0 else 1.0,
            )
            assertEquals(matching.min(), world.exposure(), "$posture, $stance, crossing $crossing, facing $facing")
        }
    }

    @Test
    fun `Aim · a wall hides every target and a low rock only a prone one`() {
        val between = Shape.Box(19.0, 14.0, 2.0, 1.0)
        val rock = duel(listOf(ScenarioCover(CoverKind.ROCK, between)))
        rock.foes[0].posture = Posture.PEEK
        assertEquals(0.5, rock.exposure())
        rock.foes[0].stance = Stance.PRONE
        assertEquals(0.0, rock.exposure())

        val wall = duel(listOf(ScenarioCover(CoverKind.BRICK_WALL, between)))
        for (posture in Posture.entries) {
            wall.foes[0].posture = posture
            assertEquals(0.0, wall.exposure(), "$posture")
        }
    }

    @Test
    fun `Aim · a man hidden behind cover can watch but not hit`() {
        val close = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(19.0, 19.0, 2.0, 0.4)))
        val far = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(19.0, 16.6, 2.0, 0.4)))
        fun watched(cover: List<ScenarioCover>, stance: Stance, bothSides: (World, Body, Body) -> Unit) {
            val world = duel(cover)
            val (soldier, foe) = world.soldier to world.foes[0]
            soldier.stance = stance
            bothSides(world, soldier, foe)
            // The same place and the same cover with the foe behind it.
            soldier.pos = foe.pos.also { foe.pos = soldier.pos }
            soldier.stance = Stance.STAND
            foe.stance = stance
            soldier.heading = PI
            bothSides(world, foe, soldier)
        }
        fun chance(world: World, from: Body, to: Body) = hitChance(world, from, to, Weapon.INSAS)
        watched(close, Stance.CROUCH) { world, hidden, open ->
            assertTrue(lineOfSight(world, hidden.pos, hidden.eyes, open.pos, open.eyes))
            assertEquals(0.0, chance(world, hidden, open))
            hidden.stance = Stance.STAND
            assertEquals(0.74, chance(world, hidden, open), 1e-12)
        }
        for (cover in listOf(emptyList(), far)) watched(cover, Stance.CROUCH) { world, low, open ->
            assertEquals(0.851, chance(world, low, open), 1e-12, "$cover")
        }

        // A man who lies there can only see over his cover to someone on higher ground.
        val rise = field.copy(
            soldier = Vec2(20.0, 20.0), foes = listOf(ScenarioFoe(5, FoeKind.BANDOOKCHI, Vec2(20.0, 12.0))),
            cover = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(19.0, 18.2, 2.0, 0.4))),
            zones = listOf(Zone(Shape.Circle(20.0, 12.0, 2.0), Surface.GROUND, ground = 2.9)),
        ).world(seed = 7)
        rise.soldier.stance = Stance.PRONE
        assertTrue(canSee(rise, rise.soldier, rise.foes[0]))
        assertEquals(0.0, chance(rise, rise.soldier, rise.foes[0]))
        rise.soldier.stance = Stance.STAND
        assertEquals(0.74, chance(rise, rise.soldier, rise.foes[0]), 1e-12)
    }

    @Test
    fun `Aim · on any ground a shot needs a clear line both ways`() {
        val rng = Rng(11)
        var oneWay = 0
        var clear = 0
        repeat(20_000) { index ->
            fun place() = Vec2(rng.between(1.0, 19.0), rng.between(1.0, 19.0))
            val zones = if (index % 4 == 0) emptyList() else List(3) {
                val at = place()
                Zone(Shape.Circle(at.x, at.y, rng.between(1.0, 6.0)), Surface.GROUND, ground = rng.between(0.0, 4.0))
            }
            val soldier = Soldier(0, place(), 100.0).apply { stance = rng.pick(Stance.entries) }
            val foe = Foe(9, FoeKind.BANDOOKCHI, place(), 100.0, Routine.Stand).apply { stance = rng.pick(Stance.entries) }
            val cover = List(3) { number ->
                // The first piece stands close in front of the soldier, where cover matters most.
                val way = foe.pos - soldier.pos
                val at = if (number == 0) soldier.pos + way * (rng.between(0.5, 2.0) / way.length) else place()
                val (w, h) = rng.between(0.2, 2.0) to rng.between(0.2, 2.0)
                val shape = if (rng.next() < 0.5) Shape.Circle(at.x, at.y, w / 2) else Shape.Box(at.x - w / 2, at.y - h / 2, w, h)
                Cover(number + 1L, rng.pick(CoverKind.entries), shape, hp = 0.0)
            }.filter { piece ->
                // Nobody can stand inside a piece.
                val (west, north, east, south) = piece.shape.bounds
                listOf(soldier, foe).none { it.pos.x in west - BODY_RADIUS..east + BODY_RADIUS && it.pos.y in north - BODY_RADIUS..south + BODY_RADIUS }
            }
            val world = World(1, Size(25.0, 25.0), soldier, nextId = 10, foes = listOf(foe), cover = cover, zones = zones)
            val there = lineOfSight(world, soldier.pos, soldier.eyes, foe.pos, foe.eyes)
            val back = lineOfSight(world, foe.pos, foe.eyes, soldier.pos, soldier.eyes)
            if (there != back) oneWay++
            if (there && back) clear++
            val at = "World $index, ${soldier.stance} at ${soldier.pos}, ${foe.stance} at ${foe.pos}"
            assertEquals(there && back, targetFactor(world, soldier, foe) > 0.0, at)
            assertEquals(there && back, targetFactor(world, foe, soldier) > 0.0, at)
        }
        assertTrue(oneWay > 200 && clear > 2000, "Clear one way $oneWay times and both ways $clear times")
    }

    @Test
    fun `Aim · hard cover that protects a ducked soldier stops his own shot past its edge`() {
        // The post is so narrow that both lines pass beside it, yet it protects 60 degrees to either side.
        fun factors(guard: Guard, foe: Vec2, change: (World) -> Unit = {}): Pair<Double, Double> {
            val world = Scenario(
                id = "post", size = Size(60.0, 60.0), soldier = Vec2(30.0, 30.0),
                cover = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(29.9, 29.0, 0.2, 0.4), id = 1)),
                foes = listOf(ScenarioFoe(5, FoeKind.BANDOOKCHI, foe)),
            ).world(seed = 7)
            world.soldier.stance = if (guard == Guard.DUCKED) Stance.CROUCH else Stance.STAND
            world.soldier.shelter = if (guard == Guard.OPEN) null else Shelter(cover = 1, heading = 0.0, guard)
            change(world)
            return targetFactor(world, world.soldier, world.foes[0]) to targetFactor(world, world.foes[0], world.soldier)
        }
        val ahead = Vec2(40.0, 20.0)
        assertEquals(0.0 to 0.0, factors(Guard.DUCKED, ahead))
        assertEquals(1.0 to 0.5, factors(Guard.PEEKING, ahead), "He is only half in view while he peeks")
        assertEquals(1.0 to 1.0, factors(Guard.OPEN, ahead))
        assertEquals(1.0 to 1.0, factors(Guard.DUCKED, Vec2(40.0, 30.0)), "A foe on the flank and the soldier can hit each other")
        for (side in listOf(-1, 1)) {
            fun at(degrees: Double) = Vec2(30.0, 30.0) + forward(side * degrees * PI / 180) * 10.0
            assertEquals(0.0 to 0.0, factors(Guard.DUCKED, at(59.9)))
            assertEquals(1.0 to 1.0, factors(Guard.DUCKED, at(60.1)), "The protection ends at 60 degrees")
        }
        assertEquals(1.0 to 1.0, factors(Guard.DUCKED, ahead) { it.removeCover(1) }, "Broken cover protects nobody")
    }

    @Test
    fun `Aim · a soldier running across or lying down is harder for a foe to hit too`() {
        val world = duel()
        fun factor() = targetFactor(world, world.foes[0], world.soldier)
        Rules.BASE.step(world, Input(mx = 1.0))
        assertEquals(0.8, factor())
        Rules.BASE.step(world, Input())
        assertEquals(1.0, factor())
        Rules.BASE.step(world, Input(my = 1.0))
        assertEquals(1.0, factor())
        world.soldier.stance = Stance.PRONE
        assertEquals(0.7, factor())
    }

    @Test
    fun `Aim · a shield is no use against a man on the same spot`() {
        val world = duel()
        val foe = world.foes[0]
        foe.pos = world.soldier.pos
        foe.posture = Posture.SHIELD
        for (heading in listOf(0.0, PI / 2, PI)) {
            foe.heading = heading
            assertEquals(1.0, world.exposure())
        }
    }

    /** A soldier with one foe this many metres east. The ground under the soldier can be raised. */
    private fun shot(metres: Double, ground: Double = 0.0, cover: List<ScenarioCover> = emptyList()) = field.copy(
        size = Size(500.0, 120.0), cover = cover,
        foes = listOf(ScenarioFoe(5, FoeKind.BANDOOKCHI, Vec2(10.0 + metres, 20.0))),
        zones = if (ground == 0.0) emptyList() else listOf(Zone(Shape.Circle(10.0, 20.0, 0.5), Surface.GROUND, ground)),
    ).world(seed = 7)

    private fun World.chance(weapon: Weapon = Weapon.INSAS, bloom: Double = 0.0) = hitChance(this, soldier, foes[0], weapon, bloom)

    @Test
    fun `Aim · hit chance is the documented formula`() {
        fun crouched(world: World) = world.apply { soldier.stance = Stance.CROUCH }
        assertEquals(0.851, crouched(shot(45.0)).chance(), 1e-12)
        assertEquals(0.95, crouched(shot(45.0, ground = 3.0)).chance())

        // High ground helps the aim even well inside the best range, and stretches the range as well.
        assertEquals(0.74 * 1.15, shot(45.0, ground = 3.0).chance(), 1e-12)
        assertEquals(0.74 * 0.675, shot(77.5).chance(), 1e-12)
        val stretched = 1 - 0.65 * (77.5 - 51.75) / (126.5 - 51.75)
        assertEquals(0.74 * 1.15 * stretched, shot(77.5, ground = 3.0).chance(), 1e-12)
        assertEquals(0.74 * 0.675, shot(77.5, ground = 2.99).chance(), 1e-12)
        assertEquals(0.0, shot(130.0).chance())
        assertEquals(0.74 * 1.15 * 0.35, shot(130.0, ground = 3.0).chance(), 1e-12)
        assertEquals(0.0, shot(146.0, ground = 3.0).chance())

        // A foe below gets nothing from the soldier's height.
        val above = shot(45.0, ground = 3.0)
        assertEquals(0.74, hitChance(above, above.foes[0], above.soldier, Weapon.INSAS), 1e-12)

        val all = crouched(shot(77.5))
        all.soldier.gait = Gait.WALK
        all.foes[0].posture = Posture.PEEK
        assertEquals(0.74 * 0.675 * 1.15 * 0.7 * 0.8 * 0.5, all.chance(bloom = 0.2), 1e-12)
    }

    @Test
    fun `Aim · a poor shot keeps a small chance and an impossible one has none`() {
        val poor = shot(77.5)
        assertEquals(0.02, poor.chance(bloom = 0.999))
        poor.soldier.gait = Gait.SPRINT
        assertEquals(0.0, poor.chance())
        poor.soldier.gait = Gait.STILL
        for (action in listOf(Action.Roll(0.0, 5), Action.Climb(5), Action.Swap(Slot.SIDE, 5))) {
            poor.soldier.action = action
            assertEquals(0.0, poor.chance(), "$action")
        }

        val hidden = shot(45.0, cover = listOf(ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(30.0, 19.0, 1.0, 2.0))))
        assertEquals(0.0, hidden.chance())
        assertEquals(0.0, hitChance(hidden, hidden.foes[0], hidden.soldier, Weapon.INSAS))
        val open = shot(45.0)
        assertEquals(0.74, hitChance(open, open.foes[0], open.soldier, Weapon.INSAS), 1e-12)
    }

    @Test
    fun `Aim · a foe judges a soldier who peeks as if he stood in the open`() {
        val world = field.copy(
            soldier = Vec2(20.0, 50.0), foes = listOf(ScenarioFoe(5, FoeKind.BANDOOKCHI, Vec2(20.0, 20.0))),
            cover = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(18.0, 49.0, 4.0, 0.5))),
        ).world(seed = 7)
        val soldier = world.soldier
        fun chances() = with(world.foes[0]) { aimChance(world, this, soldier, Weapon.INSAS) to hitChance(world, this, soldier, Weapon.INSAS) }
        repeat(15) { Rules.BASE.step(world, Input(aad = true, holdFire = true)) }
        assertEquals(Guard.DUCKED, soldier.guard)
        assertEquals(0.0 to 0.0, chances(), "Ducked, nobody can hit him")
        repeat(15) { Rules.BASE.step(world, Input(holdFire = true)) }
        assertEquals(Guard.PEEKING, soldier.guard)
        assertEquals(0.74 to 0.37, chances())
        soldier.velocity = Vec2(2.0, 0.0)
        assertEquals(0.74 * 0.8 to 0.37, chances(), "Peeking and crossing count once each, as for a foe")
        soldier.velocity = Vec2(0.0, 0.0)
        // Ducked but tall enough to be seen, so only the rule of the hard cover hides him.
        soldier.shelter = soldier.shelter?.copy(guard = Guard.DUCKED)
        assertEquals(0.0 to 0.0, chances())
    }

    @Test
    fun `Aim · peeking halves the round but not the aim`() {
        val world = shot(45.0)
        val foe = world.foes[0]
        fun aim(bloom: Double = 0.0) = aimChance(world, world.soldier, foe, Weapon.INSAS, bloom)
        for (stance in Stance.entries) for (velocity in listOf(Vec2(0.0, 0.0), Vec2(0.0, 2.0))) {
            foe.stance = stance
            foe.velocity = velocity
            foe.posture = Posture.OPEN
            val open = world.chance()
            assertEquals(open, aim(), "$stance, $velocity")
            foe.posture = Posture.PEEK
            assertEquals(open, aim(), "Peeking, $stance, $velocity")
            assertEquals(0.37, world.chance(), 1e-12)
        }
        // At either limit, twice the round's chance would be wrong.
        assertEquals(0.02, aim(bloom = 0.999))
        val high = shot(45.0, ground = 3.0).apply { soldier.stance = Stance.CROUCH; foes[0].posture = Posture.PEEK }
        assertEquals(0.95, aimChance(high, high.soldier, high.foes[0], Weapon.INSAS))
        assertEquals(0.74 * 1.15 * 1.15 / 2, high.chance(), 1e-12)
    }

    @Test
    fun `Aim · every gun follows the formula at every range, stance, gait and height`() {
        for (weapon in Weapon.entries) for (share in listOf(0.5, 1.0, 1.2, 1.5, 2.0, 2.5, 3.0)) for (ground in listOf(0.0, 3.0)) {
            val metres = weapon.bestRange * share
            val world = shot(metres, ground)
            val high = if (ground == 3.0) 1.15 else 1.0
            val best = weapon.bestRange * high
            val most = weapon.maxRange * high
            val range = when {
                metres <= best -> 1.0
                metres < most -> 1 - 0.65 * (metres - best) / (most - best)
                metres <= 1.15 * most -> 0.35
                else -> 0.0
            }
            for ((stance, steady) in Stance.entries.zip(listOf(1.0, 1.15, 1.3))) for (gait in Gait.entries) for (bloom in listOf(0.0, 0.6)) {
                world.soldier.stance = stance
                world.soldier.gait = gait
                val moving = when (gait) {
                    Gait.STILL -> 1.0
                    Gait.WALK -> weapon.moving
                    Gait.RUN -> weapon.moving / 2
                    Gait.SPRINT -> 0.0
                }
                val raw = weapon.accuracy * high * range * steady * moving * (1 - bloom)
                val expected = if (raw == 0.0) 0.0 else raw.coerceIn(0.02, 0.95)
                assertEquals(expected, world.chance(weapon, bloom), 1e-12, "${weapon.id} at $metres m, $ground m up, $stance, $gait, bloom $bloom")
            }
        }
    }
}
