package app.sherdil.rules

/** State that another module keeps in the world. It travels with copies, fingerprints and replays. */
interface Part {
    fun copy(): Part
    fun digest(into: Digest)
}

/** A light that burns for a while, such as a flare. It is out from the tick `until` on. */
data class Light(val at: Vec2, val radius: Double, val until: Long)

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
    decks: List<Deck> = emptyList(),
) {
    /** Completed ticks. */
    var tick = 0L
        internal set
    var status = Status.PLAYING
    var nextId = nextId
        internal set
    val foes = foes.toMutableList()
    val civilians = civilians.toMutableList()
    val items = items.toMutableList()
    val zones = zones.toList()
    val lamps = lamps.toList()
    val decks = decks.toList()

    /** Nobody changes his height by more than this in one tick. Without a stair people only walk on the level. */
    internal val highestStep = decks.maxOfOrNull { (it as? Deck.Stair)?.step ?: 0.0 } ?: 0.0
    private val pieces = cover.toMutableList()

    /** Change it only through removeCover and addCover, so sight never uses a piece that is gone. */
    val cover: List<Cover> get() = pieces
    private var coverGrid: CoverGrid? = null

    /** Sight and slide() reuse the list this gives, so call neither while looping over it. */
    internal val grid get() = coverGrid ?: CoverGrid(pieces).also { coverGrid = it }

    /** Lights that burn out, beside the lamps of the map. */
    val lights = mutableListOf<Light>()

    /** Where tied men lie. They are no foes any more, and still nobody may fire through them. */
    val tied = mutableListOf<Vec2>()

    /** The foes the soldier sees this tick, by id, lowest first. */
    val visible = mutableListOf<Long>()

    /** How the soldier died. Events are gone after a tick, and the last screen still has to tell him. */
    var death: Event.Kill? = null
        internal set
    var rng = Rng(seed)
        internal set

    /** Other modules' state by module name, in name order. */
    val parts = sortedMapOf<String, Part>()

    /** The names of the parts that the scenario's setups made. They belong to the authored world. */
    internal var authored = emptySet<String>()

    /** What the player asks for during this tick. */
    var controls = Input()

    /** What he asked for during the tick before, so a held button counts once. */
    var lastControls = Input()
        internal set

    /** What happened during the last completed tick, in order. */
    val events = mutableListOf<Event>()

    /** Lights a circle for this many ticks, beginning with the current one. */
    fun addLight(at: Vec2, radius: Double, ticks: Int) {
        lights.removeAll { it.until <= tick }
        lights += Light(at, radius, tick + ticks)
    }

    /** He stands on the ground there, so never inside masonry. */
    fun addFoe(kind: FoeKind, pos: Vec2, routine: Routine = Routine.Stand): Long {
        val masonry = decks.indexOfFirst { it.solid && it.covers(pos) }
        require(masonry < 0) { "Foe $nextId starts inside deck #${masonry + 1}" }
        val id = nextId++
        foes += Foe(id, kind, pos, kind.hp, routine.copy())
        return id
    }

    fun addItem(itemId: String, pos: Vec2, count: Int = 1, gun: Gun? = null, left: Double? = null, raised: Double = 0.0): Long {
        val id = nextId++
        items += Item(id, itemId, pos, count, gun, left).also { it.raised = raised }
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
        scenarioId, options, weather, lamps, terrain, decks,
    ).also {
        it.tick = tick
        it.status = status
        it.death = death
        it.rng = rng.copy()
        it.controls = controls
        it.lastControls = lastControls
        it.lights += lights
        it.tied += tied
        it.visible += visible
        it.events += events
        for ((name, part) in parts) it.parts[name] = part.copy()
        it.authored = authored
    }

    /** The first impossible fact about this world, or null when it is sound. */
    fun problem(): String? {
        fun body(name: String, body: Body) = when {
            body.pos !in size -> "$name is outside the map"
            !body.hp.isFinite() || body.hp < 0.0 -> "$name has impossible health"
            !body.heading.isFinite() -> "$name has no heading"
            !body.raised.isFinite() || body.raised < 0.0 -> "$name stands at an impossible height"
            body.vest?.let { it.fits(it.level.vestDurability) } == false -> "$name has an impossible vest"
            body.helmet?.let { it.fits(it.level.helmetDurability) } == false -> "$name has an impossible helmet"
            else -> null
        }
        body("Soldier", soldier)?.let { return it }
        for (foe in foes) body("Foe ${foe.id}", foe)?.let { return it }
        for (civilian in civilians) if (civilian.pos !in size) return "Civilian ${civilian.id} is outside the map"
        if (tied.any { it !in size }) return "A tied man is outside the map"
        for (item in items) {
            if (item.pos !in size) return "Item ${item.id} is outside the map"
            if (!item.raised.isFinite() || item.raised < 0.0) return "Item ${item.id} lies at an impossible height"
            if (item.count < 0) return "Item ${item.id} has a negative count"
            // A gun under another name would be packed as that thing, and the gun lost.
            if (item.gun != null && item.gun.weapon.id != item.itemId) return "Item ${item.id} is a ${item.itemId} and holds a gun of another kind"
            val new = itemRow(item.itemId)?.durability ?: 0.0
            if (item.left != null && !(item.left > 0.0 && item.left <= new)) return "Item ${item.id} has impossible durability"
        }
        for (light in lights) if (light.at !in size || !light.radius.isFinite() || light.radius <= 0.0) return "A light is impossible: $light"
        for (piece in cover) if (!piece.hp.isFinite() || piece.hp < 0.0) return "Cover ${piece.id} has impossible health"

        val seen = hashSetOf(soldier.id)
        val guns = Slot.entries.mapNotNull { soldier[it] } + items.mapNotNull { it.gun }
        for (id in foes.map { it.id } + civilians.map { it.id } + items.map { it.id } + cover.map { it.id } + guns.map { it.serial }) {
            if (!seen.add(id)) return "Id $id is used twice"
        }
        return null
    }
}
