package app.sherdil.rules

/** Cover is named by its id in design2/cover.json, so a map file can hold a name the game does not know. */
data class ScenarioCover(val kindId: String, val shape: Shape, val id: Long? = null) {
    constructor(kind: CoverKind, shape: Shape, id: Long? = null) : this(kind.id, shape, id)

    val kind get() = CoverKind.entries.find { it.id == kindId }
}

/** An itemId that names a weapon is a loaded gun. */
data class ScenarioItem(val id: Long, val itemId: String, val pos: Vec2, val count: Int = 1)

data class ScenarioFoe(
    val id: Long,
    val kind: FoeKind,
    val pos: Vec2,
    val routine: Routine = Routine.Stand,
    /** He is there on every level and never copied, such as the man with the intel. */
    val always: Boolean = false,
) {
    /** Radio men and leaders are there on every level too, marked or not. */
    val onEveryLevel get() = always || kind == FoeKind.RADIOWALA || kind == FoeKind.SARDAR
}

/** Someone who takes no part in the fight. Nothing can hurt him. */
data class ScenarioCivilian(val id: Long, val pos: Vec2)

/** What the soldier wears at the start. Each piece is new. */
data class Kit(val vest: ArmourLevel? = null, val helmet: ArmourLevel? = null)

/** State that a later phase gives to every new world of a scenario. It is plain data, like the scenario. */
interface Setup {
    /** The name of the part it makes. */
    val name: String

    /** The world is complete, apart from the setups that come later in the list. */
    fun make(world: World): Part

    /** Everything that is wrong with it for this scenario, in words an author can act on. */
    fun problems(scenario: Scenario): List<String> = emptyList()

    /** The same setup for a level that took these foes out and added copies of others. Each copy's id leads to the id of his original. */
    fun withMen(gone: Set<Long>, copies: Map<Long, Long>): Setup = this
}

/** One authored starting position. It is plain data, and a world built from it shares nothing mutable with it. */
data class Scenario(
    val id: String,
    val size: Size,
    val soldier: Vec2,
    val cover: List<ScenarioCover> = emptyList(),
    val items: List<ScenarioItem> = emptyList(),
    val foes: List<ScenarioFoe> = emptyList(),
    val zones: List<Zone> = emptyList(),
    val weather: Weather = Weather.CLEAR,
    val lamps: List<Vec2> = emptyList(),
    val kit: Kit = Kit(),
    val civilians: List<ScenarioCivilian> = emptyList(),
    /** The level that the number of foes was scaled for. Null as the author wrote it. */
    val level: Difficulty? = null,
    val setups: List<Setup> = emptyList(),
    /** Floors and stairs above the ground. */
    val decks: List<Deck> = emptyList(),
) {
    private val placedIds get() = cover.mapNotNull { it.id } + items.map { it.id } + foes.map { it.id } + civilians.map { it.id }

    /** The heights of the ground below a deck. A host that brings its own terrain instead of zones has to check it itself. */
    private fun groundsBelow(deck: Deck): Set<Double> {
        val grounds = hashSetOf<Double>()
        for (zone in zones) {
            if (!touching(zone.shape, deck.box)) continue
            grounds += zone.ground
            // The first zone counts wherever two lie on top of each other.
            if (deck.corners.all { it in zone.shape }) return grounds
        }
        return grounds + 0.0
    }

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
                if (piece.kind == null) add("Cover $label has unknown kind ${piece.kindId}")
                when {
                    !piece.shape.isSolid() -> add("Cover $label has invalid dimensions")
                    !piece.shape.fitsIn(map) -> add("Cover $label is outside the map")
                    soldier in piece.shape -> add("Soldier starts inside cover $label")
                }
                for (foe in foes) if (piece.shape.holds(foe.pos)) add("Foe ${foe.id} starts inside cover $label")
                for (civilian in civilians) if (piece.shape.holds(civilian.pos)) add("Civilian ${civilian.id} starts inside cover $label")
            }
            for (item in items) {
                if (item.pos !in map) add("Item ${item.id} is outside the map")
                val row = itemRow(item.itemId)
                if (row == null) add("Item ${item.id} has the unknown id ${item.itemId}")
                // A gun keeps its own rounds and a vest its own wear, so a second one needs its own item.
                if (item.count < 1) add("Item ${item.id} needs a count of 1 or more")
                else if (item.count > 1 && (row?.kind == ItemKind.WEAPON || row?.wear != null)) add("Item ${item.id} is one piece, so its count must be 1")
            }
            for (foe in foes) {
                if (foe.pos !in map) add("Foe ${foe.id} is outside the map")
                if (foe.routine is Routine.Patrol && foe.routine.points.any { it !in map }) {
                    add("Foe ${foe.id} patrols outside the map")
                }
            }
            for (civilian in civilians) if (civilian.pos !in map) add("Civilian ${civilian.id} is outside the map")
            lamps.forEachIndexed { index, lamp -> if (lamp !in map) add("Lamp #${index + 1} is outside the map") }
            zones.forEachIndexed { index, zone ->
                if (!zone.shape.isSolid() || !zone.shape.fitsIn(map)) add("Zone #${index + 1} does not fit the map")
            }
            decks.forEachIndexed { index, deck ->
                val label = "Deck #${index + 1}"
                val problem = deck.problem(map)
                if (problem != null) add("$label $problem")
                else if (groundsBelow(deck).size > 1) add("$label needs level ground below it")
                if (deck.solid) {
                    if (deck.covers(soldier)) add("Soldier starts inside deck #${index + 1}")
                    for (foe in foes) if (deck.covers(foe.pos)) add("Foe ${foe.id} starts inside deck #${index + 1}")
                    for (civilian in civilians) if (deck.covers(civilian.pos)) add("Civilian ${civilian.id} starts inside deck #${index + 1}")
                    for (item in items) if (deck.covers(item.pos)) add("Item ${item.id} lies inside deck #${index + 1}")
                }
            }
            setups.groupingBy { it.name }.eachCount().filterValues { it > 1 }.keys.forEach { add("Duplicate setup $it") }
            for (setup in setups) addAll(setup.problems(this@Scenario))
        }
    }

    fun world(seed: Long, options: Options = Options()): World {
        val problems = problems()
        require(problems.isEmpty()) { "Invalid scenario $id: ${problems.joinToString()}" }
        require(level == null || level == options.difficulty) { "Scenario $id is scaled for $level, not ${options.difficulty}" }
        var nextId = maxOf(SOLDIER_ID, placedIds.maxOrNull() ?: SOLDIER_ID) + 1
        val cover = cover.map { checkNotNull(it.kind).let { kind -> Cover(it.id ?: nextId++, kind, it.shape, kind.hp) } }
        val items = items.map { item ->
            val gun = Weapon.entries.find { it.id == item.itemId && it.firstMode != null }?.let { Gun(nextId++, it) }
            Item(item.id, item.itemId, item.pos, item.count, gun)
        }
        val man = Soldier(SOLDIER_ID, soldier, Player.HP)
        man[Slot.LONG0] = Gun(nextId++, Weapon.INSAS)
        man[Slot.SIDE] = Gun(nextId++, Weapon.PISTOL)
        man.ammo.add(Calibre.MM556, 90)
        man.ammo.add(Calibre.MM9, 26)
        man.vest = kit.vest?.newVest()
        man.helmet = kit.helmet?.newHelmet()
        val world = World(
            seed = seed,
            size = size,
            soldier = man,
            nextId = nextId,
            foes = foes.map { Foe(it.id, it.kind, it.pos, it.kind.hp, it.routine.copy()) },
            civilians = civilians.map { Civilian(it.id, it.pos) },
            items = items,
            cover = cover,
            zones = zones,
            scenarioId = id,
            options = options,
            weather = weather,
            lamps = lamps,
            decks = decks,
        )
        for (setup in setups) world.parts[setup.name] = setup.make(world)
        world.authored = setups.mapTo(hashSetOf()) { it.name }
        return world
    }

    private companion object {
        const val SOLDIER_ID = 0L
    }
}
