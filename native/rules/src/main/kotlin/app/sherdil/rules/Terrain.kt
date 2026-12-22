package app.sherdil.rules

/** The one ground that feet, eyes and bullets share. The mountain mesh replaces the map's flat zones behind this. */
interface Terrain {
    /** Metres above sea level. */
    fun height(at: Vec2): Double
    fun surface(at: Vec2): Surface

    /** True when the whole map is level, so sight can skip looking up heights. */
    val level: Boolean get() = false
}

class ZoneTerrain(zones: List<Zone>) : Terrain {
    private val zones = zones.toList()
    override val level = zones.isEmpty()
    override fun height(at: Vec2) = zones.find { at in it.shape }?.ground ?: 0.0
    override fun surface(at: Vec2) = zones.find { at in it.shape }?.surface ?: Surface.GROUND
}
