package app.sherdil.rules

import kotlin.test.Test
import kotlin.test.assertEquals

class DamageTest {
    /** The gear table keeps its numbers inside sentences, such as "absorbs 40%; durability 170". */
    private fun numberAfter(word: String, sentence: String) =
        checkNotNull(Regex("$word (\\d+)").find(sentence)) { "No $word in: $sentence" }.groupValues[1].toDouble()

    @Test
    fun `Damage · armour numbers match the gear table`() {
        val table = Design.table("gear").asJsonObject.need("gear").asJsonArray.map { it.asJsonObject }
            .filter { it.need("id").asString.matches(Regex("(vest|helmet)\\d+")) }
            .associate { row ->
                val effect = row.need("effect").asString
                row.need("id").asString to (numberAfter("absorbs", effect) / 100 to numberAfter("durability", effect))
            }
        val ours = ArmourLevel.entries.flatMap { level ->
            val number = level.ordinal + 1
            listOf(
                "vest$number" to (level.share to level.newVest().left),
                "helmet$number" to (level.share to level.newHelmet().left),
            )
        }.toMap()
        assertEquals(table, ours)
    }

    @Test
    fun `Damage · foes wear their table vest`() {
        val table = Design.table("enemies").asJsonArray.map { it.asJsonObject }
            .associate { it.need("id").asString to it.need("vest").asInt }
        val ground = Scenario(
            id = "parade", size = Size(20.0, 20.0), soldier = Vec2(10.0, 10.0),
            foes = FoeKind.entries.mapIndexed { index, kind -> ScenarioFoe(1L + index, kind, Vec2(1.0 + index, 1.0)) },
        )
        val world = ground.world(seed = 7)
        assertEquals(table, world.foes.associate { it.kind.id to (it.vest?.level?.let { level -> level.ordinal + 1 } ?: 0) })

        fun worn(kind: FoeKind) = world.foes.first { it.kind == kind }.let { it.vest?.left to it.helmet }
        assertEquals(120.0 to null, worn(FoeKind.BANDOOKCHI))
        assertEquals(240.0 to Armour(ArmourLevel.TWO, 150.0), worn(FoeKind.BHAARI))
        assertEquals(null to null, worn(FoeKind.PEHREDAR))
        assertEquals(listOf(FoeKind.BHAARI), world.foes.filter { it.helmet != null }.map { it.kind })
        assertEquals(null to null, world.soldier.vest to world.soldier.helmet)

        val late = checkNotNull(world.foe(world.addFoe(FoeKind.SARDAR, Vec2(5.0, 5.0))))
        assertEquals(ArmourLevel.TWO.newVest(), late.vest, "A foe who arrives later is dressed too")
        late.vest = null
        assertEquals(null, late.copy().vest, "A copy must not mend a broken vest")

        val bhaari = world.foes.first { it.kind == FoeKind.BHAARI }
        bhaari.vest = bhaari.vest?.copy(left = 1.0)
        assertEquals(240.0, ground.world(seed = 7).foes.first { it.kind == FoeKind.BHAARI }.vest?.left, "Each world has its own armour")
    }

    @Test
    fun `Damage · the scenario dresses the soldier`() {
        val plain = Scenario(id = "wardrobe", size = Size(9.0, 9.0), soldier = Vec2(4.0, 4.0))
        fun dressed(kit: Kit) = plain.copy(kit = kit).world(seed = 7).soldier.let { it.vest to it.helmet }

        assertEquals(Armour(ArmourLevel.TWO, 170.0) to Armour(ArmourLevel.ONE, 80.0), dressed(Kit(ArmourLevel.TWO, ArmourLevel.ONE)))
        for (level in ArmourLevel.entries) {
            assertEquals(level.newVest() to null, dressed(Kit(vest = level)))
            assertEquals(null to level.newHelmet(), dressed(Kit(helmet = level)))
        }
        assertEquals(null to null, plain.world(seed = 7).soldier.let { it.vest to it.helmet })
    }
}
