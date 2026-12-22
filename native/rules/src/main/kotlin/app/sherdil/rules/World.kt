package app.sherdil.rules

/** State that another module keeps in the world. It travels with copies, fingerprints and replays. */
interface Part {
    fun copy(): Part
    fun digest(into: Digest)
}

/** The whole state of one run. Only the rules change it, and it owns every list it holds. */
class World(
    val seed: Long,
    val size: Size,
    val soldier: Soldier,
    nextId: Long,
    foes: List<Foe> = emptyList(),
    civilians: List<Civilian> = emptyList(),
    items: List<Item> = emptyList(),
    cover: List<Cover> = emptyList(),
    zones: List<Zone> = emptyList(),
    val scenarioId: String? = null,
    val options: Options = Options(),
    val weather: Weather = Weather.CLEAR,
    lamps: List<Vec2> = emptyList(),
    val terrain: Terrain = ZoneTerrain(zones),
) {
    val zones = zones.toList()
    val lamps = lamps.toList()

    /** Completed ticks. */
    var tick = 0L
        internal set
    var status = Status.PLAYING
    var nextId = nextId
        internal set
    val foes = foes.toMutableList()
    val civilians = civilians.toMutableList()
    val items = items.toMutableList()
    private val pieces = cover.toMutableList()

    /** Change it only through breakCover and addCover, so sight never uses a piece that is gone. */
    val cover: List<Cover> get() = pieces
    private var coverGrid: CoverGrid? = null
    internal val grid get() = coverGrid ?: CoverGrid(pieces).also { coverGrid = it }

    /** The foes the soldier sees this tick, by id, lowest first. */
    val visible = mutableListOf<Long>()
    var rng = Rng(seed)
        private set

    /** Other modules' state by module name, in name order. */
    val parts = sortedMapOf<String, Part>()

    /** What the player asks for during this tick. */
    var controls = Input()

    /** What he asked for during the tick before, so a held button counts once. */
    var lastControls = Input()
        internal set

    /** What happened during the last completed tick, in order. */
    val events = mutableListOf<Event>()

    fun addFoe(kind: FoeKind, pos: Vec2, routine: Routine = Routine.Stand): Long {
        val id = nextId++
        foes += Foe(id, kind, pos, kind.hp, routine)
        return id
    }

    fun addItem(itemId: String, pos: Vec2, count: Int = 1, gun: Gun? = null): Long {
        val id = nextId++
        items += Item(id, itemId, pos, count, gun)
        return id
    }

    fun newGun(weapon: Weapon, rounds: Int = weapon.magazine) = Gun(nextId++, weapon, rounds)

    fun addCover(kind: CoverKind, shape: Shape): Long {
        val id = nextId++
        pieces += Cover(id, kind, shape, kind.hp)
        coverGrid = null
        return id
    }

    /** Takes a piece away at once, whatever its health. */
    fun removeCover(id: Long) {
        if (pieces.removeAll { it.id == id }) coverGrid = null
    }

    fun foe(id: Long): Foe? = foes.find { it.id == id }

    /** A separate world that plays on in exactly the same way. */
    fun copy() = World(
        seed, size, soldier.copy(), nextId,
        foes.map { it.copy() }, civilians.map { it.copy() }, items.map { it.copy() }, cover.map { it.copy() }, zones,
        scenarioId, options, weather, lamps, terrain,
    ).also {
        it.tick = tick
        it.status = status
        it.rng = rng.copy()
        it.controls = controls
        it.lastControls = lastControls
        it.visible += visible
        it.events += events
        for ((name, part) in parts) it.parts[name] = part.copy()
    }

    /** The first impossible fact about this world, or null when it is sound. */
    fun problem(): String? {
        fun body(name: String, pos: Vec2, hp: Double, heading: Double) = when {
            pos !in size -> "$name is outside the map"
            !hp.isFinite() || hp < 0.0 -> "$name has impossible health"
            !heading.isFinite() -> "$name has no heading"
            else -> null
        }
        body("Soldier", soldier.pos, soldier.hp, soldier.heading)?.let { return it }
        for (foe in foes) body("Foe ${foe.id}", foe.pos, foe.hp, foe.heading)?.let { return it }
        for (civilian in civilians) if (civilian.pos !in size) return "Civilian ${civilian.id} is outside the map"
        for (item in items) {
            if (item.pos !in size) return "Item ${item.id} is outside the map"
            if (item.count < 0) return "Item ${item.id} has a negative count"
        }
        for (piece in cover) if (!piece.hp.isFinite() || piece.hp < 0.0) return "Cover ${piece.id} has impossible health"

        val seen = hashSetOf(soldier.id)
        val guns = Slot.entries.mapNotNull { soldier[it] } + items.mapNotNull { it.gun }
        for (id in foes.map { it.id } + civilians.map { it.id } + items.map { it.id } + cover.map { it.id } + guns.map { it.serial }) {
            if (!seen.add(id)) return "Id $id is used twice"
        }
        return null
    }
}
