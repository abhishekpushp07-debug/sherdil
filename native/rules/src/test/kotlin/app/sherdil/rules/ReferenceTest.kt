package app.sherdil.rules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Plays the archived browser rules' recorded controls and stops at the first tick that parts from them.
 *
 * The archive has no head hits, no armour and no loss of damage with distance, so its fights part from ours on purpose:
 * - How the soldier moves, stands and tires never depends on a fight. It must match to the end.
 * - What he sees, aims at and does with his guns must match until a foe dies in either game.
 * - The health of the foes must match until the first round hits. From then on the head roll moves the later draws.
 *
 * The three counts at the end are exact on purpose. Some broken rules only make a foe fall or be hit earlier here, which
 * shortens the comparison instead of failing it, and nothing else notices. Change a count only for a rule changed on purpose.
 */
class ReferenceTest {
    private val sight = Scenario(
        id = "sight", size = Size(52.0, 44.0), soldier = Vec2(26.0, 22.0),
        cover = listOf(
            ScenarioCover(CoverKind.BOULDER, Shape.Circle(19.0, 15.5, 2.2), id = 1),
            ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(31.0, 14.0, 6.0, 1.5), id = 2),
            ScenarioCover(CoverKind.ROCK, Shape.Circle(26.0, 31.0, 1.5), id = 3),
        ),
        foes = listOf(4L to Vec2(12.0, 9.0), 5L to Vec2(40.0, 9.0), 6L to Vec2(12.0, 35.0), 7L to Vec2(40.0, 35.0))
            .map { (id, at) -> ScenarioFoe(id, FoeKind.BANDOOKCHI, at) },
    )
    private val scenarios = mapOf("range" to app.sherdil.rules.scenarios.range(), "sight" to sight)

    private inline fun <reified T : Enum<T>> named(word: String): T? =
        if (word == "-") null else enumValues<T>().first { it.name.equals(word, ignoreCase = true) }

    @Test
    fun `Reference · eight runs match the archived rules tick by tick`() {
        var world: World? = null
        var input = Input()
        var name = ""
        var kills = 0
        var hurt = false
        var died = false
        var moves = 0
        var handled = 0
        var unhurt = 0
        fun playTo(tick: Long): World {
            val now = checkNotNull(world)
            while (now.tick < tick) {
                Rules.BASE.step(now, input)
                kills += now.events.count { it is Event.Kill }
                hurt = hurt || now.events.any { it is Event.Hit }
            }
            return now
        }
        for (line in Design.text("native/rules/reference/runs.txt").lines()) {
            val words = line.split(' ')
            when (words[0]) {
                "run" -> {
                    name = line
                    input = Input()
                    hurt = false
                    died = false
                    world = scenarios.getValue(words[1]).world(words[2].toLong(), Options(autoSidearm = words[3].toBoolean()))
                }
                "in" -> {
                    // Each entry was held for twenty ticks.
                    playTo((checkNotNull(world).tick + 19) / 20 * 20)
                    input = Input(
                        words[1].toDouble(), words[2].toDouble(), words[3].toBoolean(), named<Stance>(words[4]), words[5].toBoolean(),
                        words[6].toLongOrNull(), named<FireMode>(words[7]), named<Slot>(words[8]), words[9].toBoolean(),
                    )
                }
                "at" -> {
                    val now = playTo(words[1].toLong())
                    val at = "$name, tick ${now.tick}"
                    val soldier = now.soldier
                    val gun = soldier.gun
                    fun near(want: String, got: Double, what: String) = assertEquals(want.toDouble(), got, 1e-6, "$what in $at")
                    near(words[2], soldier.pos.x, "x")
                    near(words[3], soldier.pos.y, "y")
                    near(words[4], soldier.stamina, "stamina")
                    assertEquals("${words[5]} ${words[6]}", "${soldier.gait} ${soldier.stance}".lowercase(), "Gait and stance in $at")
                    moves++

                    val foes = words[11].split(',').zip(now.foes)
                    died = died || foes.any { (hp, foe) -> hp.toDouble() == 0.0 || foe.hp == 0.0 }
                    if (died) continue
                    near(words[8], gun?.bloom ?: 0.0, "bloom")
                    val facts = listOf(
                        gun?.rounds ?: -1, soldier.ammo[Calibre.MM556], soldier.ammo[Calibre.MM9], now.visible.joinToString(",").ifEmpty { "-" }, soldier.aim.target ?: "-", soldier.action?.ticksLeft ?: 0,
                    )
                    val wanted = listOf(words[7], words[9], words[10], words[12], words[13], words[14])
                    assertEquals(wanted.joinToString(" "), facts.joinToString(" "), "Rounds, reserve, sight, target or action in $at")
                    handled++

                    if (hurt) continue
                    for ((hp, foe) in foes) near(hp, foe.hp, "health of foe ${foe.id}")
                    unhurt++
                }
            }
        }
        assertEquals(listOf(1920, 296, 100), listOf(moves, handled, unhurt))
        assertTrue(kills >= 5, "Only $kills kills, so the fights prove little")
    }
}
