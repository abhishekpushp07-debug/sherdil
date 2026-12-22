package app.sherdil.rules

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
    val zones: List<Zone> = emptyList(),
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
    val cover = cover.toMutableList()

    /** What the player asks for during this tick. */
    var controls = Input()

    /** What happened during the last completed tick, in order. */
    val events = mutableListOf<Event>()

    fun addFoe(kind: FoeKind, pos: Vec2, routine: Routine = Routine.Stand): Long {
        val id = nextId++
        foes += Foe(id, kind, pos, kind.hp, routine)
        return id
    }

    fun addItem(itemId: String, pos: Vec2, count: Int = 1): Long {
        val id = nextId++
        items += Item(id, itemId, pos, count)
        return id
    }
}
