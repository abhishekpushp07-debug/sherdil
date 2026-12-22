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
    fun `Aim · a soldier running across is harder for a foe to hit too`() {
        val world = duel()
        fun factor() = targetFactor(world, world.foes[0], world.soldier)
        Rules.BASE.step(world, Input(mx = 1.0))
        assertEquals(0.8, factor())
        Rules.BASE.step(world, Input())
        assertEquals(1.0, factor())
        Rules.BASE.step(world, Input(my = 1.0))
        assertEquals(1.0, factor())
    }
}
