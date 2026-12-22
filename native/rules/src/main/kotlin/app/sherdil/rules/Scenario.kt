package app.sherdil.rules

data class ScenarioCover(val kind: CoverKind, val shape: Shape, val id: Long? = null)

data class ScenarioItem(val id: Long, val itemId: String, val pos: Vec2, val count: Int = 1)

data class ScenarioFoe(val id: Long, val kind: FoeKind, val pos: Vec2, val routine: Routine = Routine.Stand)

/** One authored starting position. It is plain data, and a world built from it shares nothing mutable with it. */
data class Scenario(
    val id: String,
    val size: Size,
    val soldier: Vec2,
    val cover: List<ScenarioCover> = emptyList(),
    val items: List<ScenarioItem> = emptyList(),
    val foes: List<ScenarioFoe> = emptyList(),
    val zones: List<Zone> = emptyList(),
) {
    private val placedIds get() = cover.mapNotNull { it.id } + items.map { it.id } + foes.map { it.id }

    /** Everything that stops this scenario from being played, in words an author can act on. */
    fun problems(): List<String> {
        if (!positive(size.w) || !positive(size.h)) return listOf("Map has invalid dimensions")
        val map = size
        return buildList {
            placedIds.groupingBy { it }.eachCount().filterValues { it > 1 }.keys.forEach { add("Duplicate id $it") }
            if (SOLDIER_ID in placedIds) add("Id $SOLDIER_ID belongs to the soldier")
            if (soldier !in map) add("Soldier starts outside the map")
            cover.forEachIndexed { index, piece ->
                val label = piece.id ?: "#${index + 1}"
                when {
                    !piece.shape.isSolid() -> add("Cover $label has invalid dimensions")
                    !piece.shape.fitsIn(map) -> add("Cover $label is outside the map")
                    soldier in piece.shape -> add("Soldier starts inside cover $label")
                }
            }
            for (item in items) if (item.pos !in map) add("Item ${item.id} is outside the map")
            for (foe in foes) {
                if (foe.pos !in map) add("Foe ${foe.id} is outside the map")
                if (foe.routine is Routine.Patrol && foe.routine.points.any { it !in map }) {
                    add("Foe ${foe.id} patrols outside the map")
                }
            }
            zones.forEachIndexed { index, zone ->
                if (!zone.shape.isSolid() || !zone.shape.fitsIn(map)) add("Zone #${index + 1} does not fit the map")
            }
        }
    }

    fun world(seed: Long): World {
        val problems = problems()
        require(problems.isEmpty()) { "Invalid scenario $id: ${problems.joinToString()}" }
        var nextId = maxOf(SOLDIER_ID, placedIds.maxOrNull() ?: SOLDIER_ID) + 1
        val cover = cover.map { Cover(it.id ?: nextId++, it.kind, it.shape, it.kind.hp) }
        return World(
            seed = seed,
            size = size,
            soldier = Soldier(SOLDIER_ID, soldier, Player.HP),
            nextId = nextId,
            foes = foes.map { Foe(it.id, it.kind, it.pos, it.kind.hp, it.routine) },
            items = items.map { Item(it.id, it.itemId, it.pos, it.count) },
            cover = cover,
            zones = zones,
            scenarioId = id,
        )
    }

    private companion object {
        const val SOLDIER_ID = 0L
    }
}
