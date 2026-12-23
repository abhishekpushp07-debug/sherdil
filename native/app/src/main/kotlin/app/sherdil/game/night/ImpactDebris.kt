package app.sherdil.game.night

import app.sherdil.rules.CoverMaterial
import app.sherdil.rules.Surface

/** Metres per second along, across and above the incident line, and fragment half-width in metres. */
internal enum class ImpactDebris(
    val dust: Int, val tint: Int, val shade: Int,
    val travel: Double, val spread: Double, val lift: Double, val width: Double,
) {
    WOOD  (0xc09368, 0xd7a570, 0x754626, 2.70, 1.15, 1.95, .009),
    TIN   (0xa7a39b, 0xffd285, 0xffaa54, 3.04, 3.12, 1.48, .012),
    STEEL (0x878c96, 0xffefb7, 0xffb459, 3.52, 2.68, 2.22, .013),
    SAND  (0xc4ae89, 0xb58f55, 0x89643a,  .71,  .85,  .29, .018),
    STONE (0xb5b1a9, 0x847f79, 0x635f55, 1.68, 1.10, 1.77, .014),
    ICE   (0xdceffc, 0xf4fcff, 0x9ecae5, 2.52, 2.05, 2.75, .017),
    EARTH (0xb99062, 0x96643a, 0x462b1a, 1.26, 1.65, 1.54, .025),
    GRASS (0x948357, 0x807b3f, 0x3c421e, 1.04, 2.12, 2.13, .014),
    SNOW  (0xd3e4fa, 0xecf6ff, 0xb7cee4, 1.48, 2.16, 3.40, .025);

    val sparks get() = this == TIN || this == STEEL

    companion object {
        fun wall(material: CoverMaterial) = when (material) {
            CoverMaterial.WOOD -> WOOD
            CoverMaterial.TIN -> TIN
            CoverMaterial.STEEL -> STEEL
            CoverMaterial.SANDBAG -> SAND
            CoverMaterial.STONE, CoverMaterial.THINWALL -> STONE
            CoverMaterial.ICE -> ICE
            CoverMaterial.EARTH -> EARTH
        }

        fun floor(surface: Surface) = when (surface) {
            Surface.SNOW -> SNOW
            Surface.GROUND -> EARTH
            Surface.GRASS -> GRASS
            Surface.WOOD -> WOOD
        }
    }
}
