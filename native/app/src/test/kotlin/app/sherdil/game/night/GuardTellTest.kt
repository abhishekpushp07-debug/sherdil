package app.sherdil.game.night

import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.PALETTE_FLOATS
import app.sherdil.actors.rig.Vec3
import app.sherdil.ai.fight.withFighting
import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Tell
import app.sherdil.ai.minds.cancelTell
import app.sherdil.ai.minds.startTell
import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class GuardTellTest {
    private fun yard(kind: FoeKind): World {
        val man = Soldier(0, Vec2(40.0, 40.0), 100.0).apply { heading = Math.PI }
        val guard = Foe(1, kind, Vec2(40.0, 48.0), kind.hp, Routine.Stand)
        return World(7, Size(80.0, 80.0), man, 2, listOf(guard))
    }

    private fun PatrolPose.draw(world: World): FloatArray {
        val previous = world.fingerprint()
        observe(world)
        val result = FloatArray(PALETTE_FLOATS + 16)
        matrices(world).get(result)
        assertEquals(previous, world.fingerprint())
        return result
    }

    private fun FloatArray.at(bone: Bone): Vec3 {
        val base = bone.ordinal * 16
        val p = bone.rest
        fun axis(i: Int) = this[base + i] * p.x + this[base + i + 4] * p.y +
            this[base + i + 8] * p.z + this[base + i + 12]
        return Vec3(axis(0), axis(1), axis(2))
    }

    @Test fun threePatrolKindsComeUpOnAnActualHalfSecondWarningAndSettleBeforeFiring() {
        val rules = Rules.BASE.withFighting()
        val movements = mutableListOf<Vec3>()
        for (kind in listOf(FoeKind.PEHREDAR, FoeKind.BANDOOKCHI, FoeKind.DHAAVA)) {
            val world = yard(kind)
            val actor = PatrolPose(1, false)
            val control = PatrolPose(1, false)
            var cue = -1L
            var fired = false
            var peak = Vec3.ZERO
            for (step in 1..180) {
                rules.step(world, Input(holdFire = true))
                if (world.events.any { it is Tell && it.who == 1L && it.act == Act.SHOT }) cue = world.tick
                val actual = actor.draw(world)
                val plain = world.copy()
                cancelTell(plain, plain.foes.single())
                val base = control.draw(plain)
                if (cue < 0) {
                    assertArrayEquals(base, actual, .0f)
                    continue
                }
                val age = world.tick - cue
                if (age == 0L) {
                    val rise = actual[PALETTE_FLOATS + 9] - base[PALETTE_FLOATS + 9]
                    assertTrue("$kind snapped to aim at warning onset, rise $rise", rise > .13f)
                }
                val head = actual.at(Bone.HEAD) - base.at(Bone.HEAD)
                if (head.length > peak.length) peak = head
                for (foot in listOf(Bone.FOOT_L, Bone.FOOT_R)) assertEquals(base.at(foot), actual.at(foot))
                assertArrayEquals(actual, actor.draw(world), .0f)
                if (age >= 13) assertArrayEquals("$kind has not settled", base, actual, .00001f)
                if (world.events.any { it is Event.Shot && it.who == 1L }) {
                    assertEquals(15L, age)
                    fired = true
                    break
                }
            }
            assertTrue("$kind never fired", fired)
            assertTrue("$kind has no body cue, peak $peak", peak.length > .026)
            for (other in movements) assertTrue("$kind repeats $other", (peak - other).length > .035)
            movements += peak
        }
    }

    @Test fun cancellingOrHidingAThreatDoesNotInventASecondWarningOrFollowAnUnseenPlayer() {
        val world = yard(FoeKind.BANDOOKCHI)
        val foe = world.foes.single()
        val actor = PatrolPose(foe.id, false)
        world.visible.add(foe.id)
        val control = PatrolPose(foe.id, false)
        actor.draw(world)
        control.draw(world)
        assertTrue(startTell(world, foe, Act.SHOT, .5))
        Rules.EMPTY.step(world, Input()) // nobody observed the event
        val quiet = control.draw(world.copy().also { cancelTell(it, it.foes.single()) })
        assertArrayEquals(quiet, actor.draw(world), .0f)
        cancelTell(world, foe)
        assertTrue(startTell(world, foe, Act.SHOT, .5))
        val blind = actor.draw(world)
        world.soldier.raised = 5.0
        assertArrayEquals(blind, actor.draw(world), .0f)
        cancelTell(world, foe)
        assertArrayEquals(quiet, actor.draw(world), .0f)
    }
}
