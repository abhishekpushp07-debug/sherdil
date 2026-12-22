package app.sherdil.ai.n027

import app.sherdil.rules.Difficulty
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Weapon
import kotlin.test.Test
import kotlin.test.assertEquals

class DirectorTest {
    @Test
    fun `Director · one function scales reaction skill and damage`() {
        val rifleman = Difficulty.entries.map { tuned(FoeKind.BANDOOKCHI, it) }
        listOf(1.26, 0.9, 0.72, 0.585).zip(rifleman) { react, tuned -> assertEquals(react, tuned.react, 1e-9) }
        listOf(11.9, 17.0, 23.8, 30.6).zip(rifleman) { hurt, tuned -> assertEquals(hurt, Weapon.AK.damage * tuned.damage, 1e-9) }

        val kinds = Design.rows("enemies")
        val levels = Design.rows("difficulty")
        assertEquals(kinds.keys, FoeKind.entries.map { it.id }.toSet())
        assertEquals(levels.keys, Difficulty.entries.map { it.name.lowercase() }.toSet())
        for (kind in FoeKind.entries) for (difficulty in Difficulty.entries) {
            val man = kinds.getValue(kind.id)
            val level = levels.getValue(difficulty.name.lowercase())
            val authored = Tuned(
                man.number("react") * level.number("reaction"),
                man.number("skill") * level.number("skill"),
                level.number("enemy_damage"),
            )
            assertEquals(authored, tuned(kind, difficulty), "$kind on $difficulty")
        }
    }
}
