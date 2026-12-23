package app.sherdil.game.campaign

import app.sherdil.game.night.BurstKind
import app.sherdil.game.night.PatrolStart
import app.sherdil.rules.Event
import app.sherdil.rules.Weapon
import org.junit.Assert.*
import org.junit.Test

class LedgeTest {
    @Test fun theAmbushOpensAboveTheStoppedColumnAndTheSecondShotPunishesExposure() {
        for (low in listOf(true, false)) {
            val game = Rasad()
            val cast = ChapterCast(PatrolStart())
            fun tick(input: Orders) {
                game.tick(input)
                cast.sync(game, input)
            }
            repeat(335) {
                if (game.step == 0) tick(if (game.y < 31) Orders(north = 1.0) else Orders())
            }
            assertEquals(1, game.step)
            val column = ArrayList<Double>()
            game.scene { kind, _, y, _ -> if (kind == Feature.MULE) column += y }
            assertEquals(12, column.size)
            val shots = mutableListOf<Int>()
            var sawDust = false
            var warned = false
            for (elapsed in 1..180) {
                tick(Orders(low = low && elapsed >= 95))
                if (elapsed < 150 && game.risk > 0f) warned = true
                val effects = cast.patrol.session.bursts.effects
                if (effects.any { it.kind == BurstKind.MISS && it.from.z < 394 }) sawDust = true
                val shot = cast.world.events.filterIsInstance<Event.Shot>().singleOrNull() ?: continue
                shots += elapsed
                assertEquals(Weapon.AK, shot.weapon)
                val guard = requireNotNull(cast.world.foe(shot.who))
                assertTrue(guard.raised > 2.0)
                val tracer = effects.single { it.kind == BurstKind.TRACER && it.age == 0 }
                assertTrue(tracer.from.y > guard.raised + .5)
                val hit = elapsed == 150 && !low
                assertEquals(hit, cast.world.events.any { it is Event.Hit })
                assertEquals(!hit, cast.world.events.any { it is Event.Miss })
            }
            assertEquals(2, shots.size)
            assertTrue(shots.first() in 1..75)
            assertEquals(150, shots.last())
            assertTrue(warned)
            assertTrue(sawDust)
            assertEquals(if (low) 100 else 82, game.hp)
            val after = ArrayList<Double>()
            game.scene { kind, _, y, _ ->
                if (kind == Feature.MULE) after += y
                if (kind == Feature.ROCK && y > 37) assertTrue(y > column.max())
            }
            assertEquals(column, after)
        }
    }
}
