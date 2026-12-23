package app.sherdil.ai.fight

import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Gun
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.trigger
import kotlin.test.Test
import kotlin.test.assertEquals

class FoeRateTest {
    /** The fewest ticks from a round to the one a whole burst later. */
    private fun fastest(rounds: List<Long>, burst: Int) = rounds.zip(rounds.drop(burst)) { a, b -> b - a }.min()

    @Test
    fun `Combat · no foe fires faster than the gun allows the soldier`() {
        val rules = Rules.BASE.withFighting()
        val slow = mutableListOf<String>()
        for (weapon in Weapon.entries.filter { it.rpm > 0.0 }) {
            val his = mutableListOf<Long>()
            val gun = Gun(1, weapon, 1000)
            for (tick in 0L until 3000L) repeat(trigger(gun, held = true)) { his += tick }

            val world = Scenario("rate", Size(60.0, 60.0), Vec2(30.0, 10.0), foes = listOf(ScenarioFoe(100, FoeKind.NISHANCHI, Vec2(30.0, 20.0)))).world(seed = 5)
            val foe = world.foes[0]
            takeGun(world, foe)
            giveGun(world, foe, world.newGun(weapon, 1000))
            fighterOf(world, foe).holds = true
            val foes = mutableListOf<Long>()
            repeat(3000) {
                world.soldier.hp = 1e6
                rules.step(world, Input(holdFire = true))
                repeat(world.events.count { it is Event.Shot }) { foes += world.tick }
            }
            val soldier = fastest(his, weapon.burstRounds)
            val foeBest = fastest(foes, weapon.burstRounds)
            if (foeBest < soldier) slow += "$weapon: $foeBest ticks, the soldier needs $soldier"
        }
        assertEquals(emptyList(), slow)
    }
}
