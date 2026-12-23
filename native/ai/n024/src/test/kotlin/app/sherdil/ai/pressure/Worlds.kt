package app.sherdil.ai.pressure

import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Foe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Slot
import app.sherdil.rules.Soldier
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.Zone
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.File

/** An empty field of 100 metres with the soldier, who holds the rifle and faces north. */
internal fun field(soldier: Vec2 = Vec2(50.0, 50.0), seed: Long = 7, zones: List<Zone> = emptyList()) =
    World(seed, Size(100.0, 100.0), Soldier(0, soldier, 100.0), nextId = 1, zones = zones).also { it.soldier[Slot.LONG0] = it.newGun(Weapon.INSAS) }

internal fun World.man(x: Double, y: Double, kind: FoeKind = FoeKind.BANDOOKCHI): Foe = foe(addFoe(kind, Vec2(x, y)))!!

/** One row of a design table. */
internal fun row(table: String, id: String): JsonObject =
    JsonParser.parseString(File(System.getProperty("repo"), "design2/$table.json").readText()).asJsonArray.map { it.asJsonObject }.single { it["id"].asString == id }

/** Low walls all round a place, so a man there sees everything but cannot walk away. */
internal fun World.pen(at: Vec2) {
    for (side in listOf(-1.4, 0.8)) {
        piece(CoverKind.SANDBAG_WALL, at.x - 1.4, at.y + side, at.x + 1.4, at.y + side + 0.6)
        piece(CoverKind.SANDBAG_WALL, at.x + side, at.y - 1.4, at.x + side + 0.6, at.y + 1.4)
    }
}

/** A piece from its west, north, east and south edges. */
internal fun World.piece(kind: CoverKind, west: Double, north: Double, east: Double, south: Double) =
    addCover(kind, Shape.Box(west, north, east - west, south - north))
