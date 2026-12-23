package app.sherdil.actors.walk

import app.sherdil.actors.hold.Recent
import app.sherdil.actors.hold.arm
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.solve
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Gait
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.forward
import app.sherdil.rules.plus
import app.sherdil.rules.times
import app.sherdil.rules.turn
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

/** He turns on the spot or in his walk by any angle: his gun, his hips and his chest go round on the same side, unless a target decides which way his arms reach it sooner. */
class TurnTest {
    private fun way(degrees: Int) = forward(Math.toRadians(degrees.toDouble()))
    private fun Vec3.yaw() = StrictMath.atan2(x, -z)

    /** How far the gun and the hips went round, to the left below 0, how far the hips went back on their way, and the most that the chest turned in one tick, in degrees. */
    private class Shown(val name: String, val gun: Double, val hips: Double, val back: Double, val chest: Double)

    private fun turned(stance: Stance, by: Int, gait: Gait, weapon: Weapon?): Shown {
        val world = field(Vec2(50.0, 50.0), if (weapon == null) emptyList() else listOf(ScenarioFoe(5, FoeKind.PEHREDAR, Vec2(50.0, 38.0))))
        world.arm(weapon ?: Weapon.INSAS)
        world.foes.forEach { it.hp = 1e9 }
        val recent = Recent(world.soldier.id)
        val walker = Walker(world.soldier.id, 7)
        recent.observe(world)
        walker.observe(world, recent)
        var before = doubleArrayOf(0.0, 0.0, 0.0)
        var gun = 0.0
        var hips = 0.0
        var covered = 0.0
        var chest = 0.0
        for (tick in 1..100) {
            if (weapon != null && tick == 40) world.foes[0].hp = 0.0
            if (weapon != null && tick == 41) world.foes[0].also { it.hp = 1e9; it.pos = world.soldier.pos + way(by) * 12.0 }
            val turns = weapon == null && tick == 41
            Rules.BASE.step(world, (if (turns) stick(Gait.WALK, way(by)) else if (weapon != null) stick(gait, way(0)) else Input()).copy(stance = stance, holdFire = true))
            recent.observe(world)
            walker.observe(world, recent)
            val moment = walker.sample(1.0)
            val body = solve(moment.pose, moment.placement)
            val now = doubleArrayOf(Math.toRadians(recent.aim(1.0)!!.heading), (body[Bone.PELVIS].turn * Vec3.FORWARD).yaw(), (body[Bone.CHEST].turn * Vec3.FORWARD).yaw())
            if (tick >= 41) {
                gun += turn(before[0], now[0])
                hips += turn(before[1], now[1])
                covered += abs(turn(before[1], now[1]))
                chest = maxOf(chest, abs(turn(before[2], now[2])))
            }
            before = now
        }
        return Shown("${weapon ?: "no target"} $gait $stance by $by", Math.toDegrees(gun), Math.toDegrees(hips), Math.toDegrees(covered - abs(hips)) / 2, Math.toDegrees(chest))
    }

    /** None of [cases] may show what [bad] finds. */
    private fun none(cases: List<Shown>, what: String, bad: (Shown) -> Boolean) {
        val found = cases.filter(bad)
        assertTrue(found.isEmpty(), "$what in ${found.size} of ${cases.size}: " + found.take(4).joinToString { "${it.name}: gun %.0f, hips %.0f and %.1f back, chest %.1f in a tick".format(it.gun, it.hips, it.back, it.chest) })
    }

    private fun turns(stance: Stance, chest: Double) {
        val cases = angles.map { turned(stance, it, Gait.STILL, null) }
        none(cases, "Hips against the gun") { abs(it.gun - it.hips) > 180 }
        none(cases, "A chest that snaps") { it.chest > chest }
    }

    private val angles = -180..180 step 15

    @Test fun `standing he turns his hips to the side of his gun, by any angle`() = turns(Stance.STAND, 16.0)
    @Test fun `crouched he turns his hips to the side of his gun, by any angle`() = turns(Stance.CROUCH, 10.0)

    @Test fun `towards a target behind him his hips keep to one side`() {
        val cases = listOf(Weapon.INSAS, Weapon.PISTOL).flatMap { gun -> listOf(Gait.STILL, Gait.WALK).flatMap { gait -> listOf(Stance.STAND, Stance.CROUCH).flatMap { stance -> angles.filter { abs(it) >= 120 }.map { turned(stance, it, gait, gun) } } } }
        none(cases, "Hips that turn back") { it.back > 25 }
        none(cases, "A chest that snaps") { it.chest > 20 }
    }

    @Test fun `he looks where he turns and not aside`() {
        val aside = (0..40L).flatMap { nature ->
            val world = field(Vec2(50.0, 50.0))
            val walker = Walker(world.soldier.id, nature)
            walker.observe(world)
            (1..80).mapNotNull { tick ->
                Rules.BASE.step(world, (if (tick == 41) stick(Gait.WALK, way(150)) else Input()).copy(stance = Stance.CROUCH))
                walker.observe(world)
                val body = walker.sample(1.0).let { solve(it.pose, it.placement) }
                fun off(bone: Bone) = Math.toDegrees(abs(turn((body[bone].turn * Vec3.FORWARD).yaw(), world.soldier.heading)))
                if (tick > 62 && off(Bone.PELVIS) > 10 && off(Bone.HEAD) > 20) "nature $nature at $tick: %.0f degrees".format(off(Bone.HEAD)) else null
            }
        }
        assertTrue(aside.isEmpty(), "${aside.size}: ${aside.take(4)}")
    }
}
