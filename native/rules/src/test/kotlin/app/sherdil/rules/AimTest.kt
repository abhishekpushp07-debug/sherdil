package app.sherdil.rules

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
}
