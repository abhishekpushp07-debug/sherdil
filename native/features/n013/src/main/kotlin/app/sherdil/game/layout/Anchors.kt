package app.sherdil.game.layout

import app.sherdil.game.layout.AnchorKind.*
import app.sherdil.game.layout.Origin.*

enum class AnchorKind { BUTTON, PANEL, STICK }

/** Centres and sizes in logical units. The movement stick is a hint point, never a hit box. */
data class Anchor(
    val id: String,
    val kind: AnchorKind,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
) {
    val left get() = x - width / 2
    val right get() = x + width / 2
    val top get() = y - height / 2
    val bottom get() = y + height / 2
}

private enum class Origin { TOP_LEFT, TOP_CENTRE, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_CENTRE, BOTTOM_RIGHT }

private data class Offset(
    val id: String,
    val kind: AnchorKind,
    val origin: Origin,
    val dx: Int,
    val dy: Int,
    val width: Int,
    val height: Int = width,
)

private fun action(id: String, dx: Int, dy: Int, diameter: Int = 100) =
    Offset(id, BUTTON, BOTTOM_RIGHT, dx, dy, diameter)

// Layout descriptions in design2/screens.json (SHA-256 72d36e0ae04518274321e7b2fe8fab8e07d6673d800e198b8ce2112eec414e3d).
// S010.04 offsets in specs/S010/tasks.md (SHA-256 45a97dd3eeee74ae2c381d2a8902cb7198e26002af6562c868b758f3f4f997e2).
private val mapPanel = Offset("map", PANEL, TOP_LEFT, 116, 116, 200)
private val health = Offset("health", PANEL, TOP_LEFT, 146, 263, 260, 70)
private val pause = Offset("pause", BUTTON, TOP_RIGHT, 66, 66, 100)
private val grenade = action("grenade", 380, 80, 104)

private val landscape = listOf(
    action("aad", 100, 110, 140),
    action("lot", 260, 90, 120),
    action("reload", 90, 275, 104),
    action("stance", 230, 240, 104),
    grenade,
    action("swap", 90, 400, 104),
    action("heal", 360, 210, 104),
    action("loot", 225, 370, 120),
    action("khukri", 355, 340, 104),
    action("hold", 90, 525),
    mapPanel, health, pause,
    Offset("objective", PANEL, TOP_CENTRE, 0, 51, 420, 70),
    Offset("eye", PANEL, TOP_CENTRE, 0, 130, 60),
    Offset("weapons", PANEL, BOTTOM_CENTRE, 0, 56, 260, 80),
    Offset("stick", STICK, BOTTOM_LEFT, 180, 230, 0),
)

private val square = listOf(
    action("aad", 68, 100, 120),
    action("reload", 68, 232),
    action("swap", 68, 344),
    action("hold", 68, 456),
    action("lot", 182, 80),
    action("stance", 182, 192),
    action("loot", 182, 304),
    action("grenade", 284, 80),
    action("heal", 284, 192),
    action("khukri", 284, 304),
    mapPanel, health, pause,
    Offset("objective", PANEL, TOP_RIGHT, 232, 51, 200, 70),
    Offset("eye", PANEL, TOP_CENTRE, -58, 46, 60),
    Offset("weapons", PANEL, BOTTOM_LEFT, 166, 56, 300, 80),
    Offset("stick", STICK, BOTTOM_LEFT, 150, 300, 0),
)

/** Resolve only on resize. Drawing and touch handling can share the returned positions. */
fun resolveAnchors(view: LogicalView): List<Anchor> {
    val offsets = when (view.layout) {
        LayoutClass.LANDSCAPE -> landscape
        LayoutClass.SQUARE -> square
        LayoutClass.UPRIGHT -> return emptyList()
    }
    return offsets.map { item ->
        val x = when (item.origin) {
            TOP_LEFT, BOTTOM_LEFT -> item.dx.toFloat()
            TOP_RIGHT, BOTTOM_RIGHT -> view.width - item.dx
            TOP_CENTRE -> view.width / 2 + item.dx
            BOTTOM_CENTRE -> {
                // Keep the weapon strip at least 16 units left of the action cluster.
                val clusterLeft = view.width - grenade.dx - grenade.width / 2f
                minOf(view.width / 2 + item.dx, clusterLeft - 16 - item.width / 2f)
            }
        }
        val y = when (item.origin) {
            TOP_LEFT, TOP_CENTRE, TOP_RIGHT -> item.dy.toFloat()
            BOTTOM_LEFT, BOTTOM_CENTRE, BOTTOM_RIGHT -> view.height - item.dy
        }
        Anchor(item.id, item.kind, x, y, item.width.toFloat(), item.height.toFloat())
    }
}
