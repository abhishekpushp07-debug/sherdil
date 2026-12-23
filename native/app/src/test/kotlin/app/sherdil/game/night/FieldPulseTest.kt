package app.sherdil.game.night

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.NIGHT_RULES
import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class FieldPulseTest {
    private val tick = 33_333_334L

    private fun battle(damage: Rule): NightSession {
        val post = chowki7().withArmouryDoor()
        val rules = NIGHT_RULES.withArmouryDoor().withSignalStair().with(Stage.DAMAGE, damage)
        return NightSession(Attempt(post, rules, 7L)).apply { frame(0L) }
    }

    private fun World.wound(target: Body, by: Body, harm: Double) =
        applyHit(this, Hit(target.id, harm, Cause.BLAST, by.pos, by.id))

    @Test fun hurtSurvivesSeveralTicksButIsDeliveredOnlyOnce() {
        val game = battle { world ->
            if (world.tick < 2L) world.wound(world.soldier, world.foes.first(), 5.0)
        }
        assertEquals(3, game.frame(3 * tick))
        assertTrue(game.world.soldier.hp < 100.0)
        assertTrue(game.world.events.none { it is Event.Hit })
        val before = game.world.fingerprint()
        assertEquals(FieldPulse.HURT, game.takePulse())
        assertEquals(FieldPulse.NONE, game.takePulse())
        assertEquals(before, game.world.fingerprint())
        game.frame(4 * tick)
        assertEquals(FieldPulse.NONE, game.takePulse())
    }

    @Test fun theLastAutomaticRoundTapsOnceAndAnEmptyGunStaysQuiet() {
        val post = chowki7().withArmouryDoor()
        val guard = ScenarioFoe(101L, FoeKind.NISHANCHI, Vec2(75.0, 183.0))
        val lane = post.scenario.copy(soldier = Vec2(15.0, 183.0), foes = listOf(guard))
        val rules = NIGHT_RULES.withArmouryDoor().withSignalStair().with(Stage.DAMAGE) { world ->
            if (world.tick == 0L) shootAt(world, world.foes.single(), guard.kind.weapon, world.soldier, 0.0)
        }
        val game = NightSession(Attempt(post.copy(scenario = lane), rules, 7L))
        val gun = checkNotNull(game.world.soldier.gun)
        gun.rounds = 1
        game.frame(0L)
        game.frame(tick)
        assertEquals(FieldPulse.NONE, game.takePulse()) // incoming miss
        game.target(guard.id)
        var frame = 1
        while (gun.rounds > 0 && frame < 37) game.frame(++frame * tick)
        assertEquals(0, gun.rounds)
        assertTrue(Event.Dry(gun.weapon) in game.world.events)
        assertEquals(FieldPulse.TAP, game.takePulse())
        game.frame(++frame * tick)
        assertEquals(FieldPulse.NONE, game.takePulse())
    }

    @Test fun twoCreditedKillsGiveOneBoomButOtherDeathsAndNonlethalOutgoingHitsAreQuiet() {
        val game = battle { world ->
            val man = world.soldier
            val foes = world.foes
            when (world.tick) {
                0L -> {
                    world.wound(foes[0], man, 1.0)
                    world.wound(foes[1], foes[2], 999.0)
                }
                1L -> {
                    world.wound(foes[0], man, 999.0)
                    world.wound(foes[2], man, 999.0)
                }
            }
        }
        game.world.addFoe(FoeKind.PEHREDAR, Vec2(15.0, 183.0))
        game.frame(tick)
        assertTrue(game.world.events.any { it is Event.Kill })
        assertEquals(FieldPulse.NONE, game.takePulse())
        game.frame(2 * tick)
        assertEquals(2, game.world.events.count { it is Event.Kill && it.who == game.world.soldier.id })
        assertEquals(FieldPulse.BOOM, game.takePulse())
        assertEquals(FieldPulse.NONE, game.takePulse())
    }

    @Test fun injuryTakesPriorityWhenAnUnpresentedFrameAlreadyHasAKill() {
        val game = battle { world ->
            val man = world.soldier
            val foes = world.foes
            when (world.tick) {
                0L -> world.wound(foes[0], man, 999.0)
                1L -> world.wound(man, foes[1], 5.0)
                2L -> world.wound(foes[1], man, 999.0)
            }
        }
        game.frame(tick)
        game.frame(3 * tick)
        assertEquals(FieldPulse.HURT, game.takePulse())
        assertEquals(FieldPulse.NONE, game.takePulse())
    }

    @Test fun cancellationAndRetryDropUnpresentedPulses() {
        val game = battle { world -> world.wound(world.soldier, world.foes.first(), 5.0) }
        game.frame(tick)
        game.pause()
        assertEquals(FieldPulse.NONE, game.takePulse())
        game.frame(2 * tick)
        game.frame(3 * tick)
        game.world.status = Status.LOST
        game.retry()
        assertEquals(FieldPulse.NONE, game.takePulse())
    }
}
