package app.sherdil.game.terrain

internal data class TerrainPoint(val east: Double, val south: Double, val up: Double)

/** Metres from the northwest corner. Filament uses X east, Y up, Z south. */
internal object TerrainFrame {
    fun write(xyz: FloatArray, offset: Int, east: Double, south: Double, up: Double) {
        xyz[offset] = east.toFloat()
        xyz[offset + 1] = up.toFloat()
        xyz[offset + 2] = south.toFloat()
    }

    fun read(xyz: FloatArray, offset: Int) = TerrainPoint(
        east = xyz[offset].toDouble(),
        south = xyz[offset + 2].toDouble(),
        up = xyz[offset + 1].toDouble(),
    )
}
